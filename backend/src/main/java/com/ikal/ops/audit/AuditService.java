package com.ikal.ops.audit;

import com.ikal.ops.audit.domain.AuditEvent;
import com.ikal.ops.audit.repository.AuditEventRepository;
import com.ikal.ops.audit.service.PermissionDeniedRiskService;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import com.ikal.ops.common.logging.SensitiveLogSanitizer;
import com.ikal.ops.common.money.Currencies;
import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.UserType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Set<String> SKB_ORDER_STATUSES = Set.of(
            "DRAFT", "PLACED", "ACCEPTED", "SENT_TO_KITCHEN", "PREPARING", "READY",
            "OUT_FOR_DELIVERY", "COMPLETED", "CANCELLED", "REFUND_REQUESTED", "REFUNDED");
    private static final Set<String> REFUND_AUDIT_ACTIONS = Set.of(
            "REQUESTED", "APPROVED", "REJECTED", "SUBMITTED_TO_PROVIDER", "COMPLETED", "FAILED");
    private static final Set<String> SKB_PAYMENT_STATUSES = Set.of(
            "INITIATED", "AUTHORIZED", "CAPTURED", "FAILED", "CANCELLED", "REFUNDED", "PARTIALLY_REFUNDED");
    private static final Set<String> SKB_PAYMENT_STATUS_TRANSITIONS = Set.of(
            "INITIATED->AUTHORIZED", "INITIATED->FAILED", "INITIATED->CANCELLED",
            "AUTHORIZED->CAPTURED", "AUTHORIZED->FAILED", "AUTHORIZED->CANCELLED",
            "CAPTURED->PARTIALLY_REFUNDED", "CAPTURED->REFUNDED",
            "PARTIALLY_REFUNDED->REFUNDED");
    private static final Set<String> PAYMENT_STATUS_SOURCES = Set.of(
            "API", "WEBHOOK", "PROVIDER_VERIFICATION", "SYSTEM");
    private static final Set<String> SKB_COMPLAINT_STATUSES = Set.of(
            "OPEN", "IN_REVIEW", "WAITING_CUSTOMER", "RESOLVED", "REJECTED", "CLOSED");
    private static final Set<String> OPEN_COMPLAINT_STATUSES = Set.of(
            "OPEN", "IN_REVIEW", "WAITING_CUSTOMER");
    private static final Set<String> CLOSED_COMPLAINT_STATUSES = Set.of(
            "RESOLVED", "REJECTED", "CLOSED");
    private static final Set<String> SKB_JOB_APPLICATION_STATUSES = Set.of(
            "SUBMITTED", "UNDER_REVIEW", "SHORTLISTED", "INTERVIEW", "ACCEPTED", "REJECTED", "WITHDRAWN");
    private static final Set<String> SKB_EMPLOYEE_MUTABLE_FIELDS = Set.of(
            "legalEntityId", "brandId", "employeeNumber", "fullNameEn", "fullNameAr",
            "phone", "email", "hireDate", "status");
    private static final Set<String> SKB_SENSITIVE_FILE_PURPOSES = Set.of(
            "CV", "EMPLOYEE_DOCUMENT", "LEGAL_ENTITY_CERTIFICATE", "COMPLAINT_ATTACHMENT");
    private static final Set<String> SKB_PUBLIC_CONTENT_RESOURCE_TYPES = Set.of(
            "PAGE", "CONTENT_BLOCK", "BANNER", "FAQ", "LEGAL_DOCUMENT");
    private static final Set<String> SKB_LEGAL_DOCUMENT_TYPES = Set.of(
            "PRIVACY_POLICY", "TERMS_AND_CONDITIONS", "COOKIE_POLICY",
            "APPLICANT_PRIVACY_NOTICE", "CUSTOMER_PRIVACY_NOTICE", "EMPLOYEE_PRIVACY_NOTICE",
            "REFUND_POLICY", "DELIVERY_POLICY");
    private static final Set<String> SKB_LEGAL_DOCUMENT_MUTABLE_FIELDS = Set.of(
            "type", "version", "titleEn", "titleAr", "bodyEn", "bodyAr", "status", "publishedAt");
    private static final Set<String> BULK_EXPORT_FORMATS = Set.of("CSV", "XLSX", "JSON", "PDF");

    private final AuditEventRepository repository;
    private final RequestContextProvider contextProvider;
    private final PermissionDeniedRiskService permissionDeniedRiskService;

    public AuditService(
            AuditEventRepository repository,
            RequestContextProvider contextProvider,
            PermissionDeniedRiskService permissionDeniedRiskService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.contextProvider = Objects.requireNonNull(contextProvider, "contextProvider is required");
        this.permissionDeniedRiskService = Objects.requireNonNull(
                permissionDeniedRiskService, "permissionDeniedRiskService is required");
    }

    @Transactional
    public AuditEvent record(AuditCommand command) {
        Objects.requireNonNull(command, "command is required");
        Optional<RequestContext> context = contextProvider.current();

        AuditEvent event = new AuditEvent(
                command.ikalCompanyId() != null ? command.ikalCompanyId() : context.map(RequestContext::ikalCompanyId).orElse(null),
                command.legalEntityId() != null ? command.legalEntityId() : context.map(RequestContext::legalEntityId).orElse(null),
                command.brandId(),
                resolveActorUserId(command, context),
                command.action(),
                command.resourceType(),
                command.resourceId());

        context.ifPresent(requestContext ->
                event.attachRequest(requestContext.ipAddress(), requestContext.userAgent(),
                        requestContext.requestId(), requestContext.correlationId()));
        event.attachDetails(command.detailsJson());

        return repository.save(event);
    }

    @Transactional
    public void recordPermissionDenied(CurrentUser user, String permissionCode, RequiredScope scope) {
        Optional<RequestContext> context = contextProvider.current();
        CurrentUser effectiveUser = user != null
                ? user
                : context.map(RequestContext::currentUser).orElse(null);

        Map<String, String> details = new LinkedHashMap<>();
        details.put("permissionCode", permissionCode == null || permissionCode.isBlank() ? "<none>" : permissionCode);
        details.put("scopeType", scope == null ? "UNKNOWN" : scope.type().name());
        details.put("scopeId", scope == null ? "<none>" : scope.resourceId().toString());
        details.put("actorPresent", Boolean.toString(effectiveUser != null));

        record(AuditCommand.of(
                        effectiveUser == null
                                ? context.map(RequestContext::ikalCompanyId).orElse(null)
                                : effectiveUser.ikalCompanyId(),
                        scope == null ? context.map(RequestContext::legalEntityId).orElse(null) : legalEntityId(scope),
                        brandId(scope),
                        effectiveUser == null ? null : effectiveUser.userId(),
                        "security.permission.denied",
                        scope == null ? "UNKNOWN" : scope.type().name(),
                        scope == null ? null : scope.resourceId())
                .withDetails(jsonDetails(details)));
        permissionDeniedRiskService.evaluate(effectiveUser);
    }

    /** Records successful access that was allowed by the CEO's broad-scope policy. */
    @Transactional
    public AuditEvent recordCeoBroadAccess(CurrentUser user, String permissionCode, RequiredScope scope) {
        Objects.requireNonNull(user, "user is required");
        Objects.requireNonNull(scope, "scope is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("permissionCode", textOrDefault(permissionCode, "<none>"));
        details.put("scopeType", scope.type().name());
        details.put("scopeId", scope.resourceId().toString());
        details.put("accessBasis", "CEO_BROAD_SCOPE");
        return record(AuditCommand.of(
                        user.ikalCompanyId(), legalEntityId(scope), brandId(scope), user.userId(),
                        "security.ceo.broad_access", scope.type().name(), scope.resourceId())
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records an authorized unmasked customer contact read. Phone, email, and address values
     * must never be supplied to the audit trail.
     */
    @Transactional
    public AuditEvent recordCustomerSensitiveDataRead(
            UUID ikalCompanyId, UUID actorUserId, UUID customerId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("permissionCode", "customer.sensitive.read");
        details.put("scopeType", ScopeType.IKAL_COMPANY.name());
        details.put("scopeId", ikalCompanyId.toString());
        details.put("sensitiveValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId,
                        null,
                        actorUserId,
                        "customer.sensitive_data.read",
                        "CUSTOMER",
                        customerId)
                .withDetails(jsonDetails(details)));
    }

    @Transactional
    public AuditEvent recordSensitiveRead(String resourceType, UUID resourceId) {
        return recordForCurrentUser("audit.sensitive.read", resourceType, resourceId, null);
    }

    /**
     * Records an authorized read of an employee's sensitive HR data. Only access metadata is
     * retained; employee field values and document contents must never be supplied to the audit
     * trail. SKB v3 permits this access at legal-entity or brand scope only.
     */
    @Transactional
    public AuditEvent recordEmployeeSensitiveDataRead(
            UUID ikalCompanyId,
            UUID actorUserId,
            UUID employeeId,
            RequiredScope authorizedScope) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(employeeId, "employeeId is required");
        Objects.requireNonNull(authorizedScope, "authorizedScope is required");
        if (authorizedScope.type() != ScopeType.LEGAL_ENTITY
                && authorizedScope.type() != ScopeType.BRAND) {
            throw new IllegalArgumentException(
                    "employee sensitive data reads require LEGAL_ENTITY or BRAND scope");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("permissionCode", "hr.employee.sensitive.read");
        details.put("scopeType", authorizedScope.type().name());
        details.put("scopeId", authorizedScope.resourceId().toString());
        details.put("sensitiveValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId,
                        legalEntityId(authorizedScope),
                        brandId(authorizedScope),
                        actorUserId,
                        "hr.employee.sensitive_data.read",
                        "EMPLOYEE",
                        employeeId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records an authorized update of sensitive employee data using field names only. Before/after
     * values, document identifiers, and document contents are deliberately excluded.
     */
    @Transactional
    public AuditEvent recordEmployeeSensitiveDataUpdated(
            UUID ikalCompanyId,
            UUID actorUserId,
            UUID employeeId,
            RequiredScope authorizedScope,
            Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(employeeId, "employeeId is required");
        Objects.requireNonNull(authorizedScope, "authorizedScope is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        if (authorizedScope.type() != ScopeType.LEGAL_ENTITY
                && authorizedScope.type() != ScopeType.BRAND) {
            throw new IllegalArgumentException(
                    "employee sensitive data updates require LEGAL_ENTITY or BRAND scope");
        }

        TreeSet<String> normalizedFields = new TreeSet<>();
        for (String field : changedFields) {
            if (field == null || field.isBlank()) {
                throw new IllegalArgumentException("changedFields must contain only SKB Employee field names");
            }
            String normalized = field.trim();
            if (!SKB_EMPLOYEE_MUTABLE_FIELDS.contains(normalized)) {
                throw new IllegalArgumentException(
                        "changedFields must contain only SKB Employee field names");
            }
            normalizedFields.add(normalized);
        }
        if (normalizedFields.isEmpty()) {
            throw new IllegalArgumentException("at least one changed employee field is required");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("permissionCode", "hr.employee.sensitive.update");
        details.put("scopeType", authorizedScope.type().name());
        details.put("scopeId", authorizedScope.resourceId().toString());
        details.put("changedFields", String.join(",", normalizedFields));
        details.put("sensitiveValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId,
                        legalEntityId(authorizedScope),
                        brandId(authorizedScope),
                        actorUserId,
                        "hr.employee.sensitive_data.updated",
                        "EMPLOYEE",
                        employeeId)
                .withDetails(jsonDetails(details)));
    }

    @Transactional
    public AuditEvent recordSensitiveWrite(String resourceType, UUID resourceId) {
        return recordForCurrentUser("audit.sensitive.write", resourceType, resourceId, null);
    }

    /**
     * Records a successful sensitive-file download without retaining a filename, storage key,
     * signed URL, content type, or file contents. Call only after download authorization succeeds.
     */
    @Transactional
    public AuditEvent recordSensitiveFileDownloaded(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID fileAssetId,
            String filePurpose) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(fileAssetId, "fileAssetId is required");
        if (filePurpose == null || filePurpose.isBlank()) {
            throw new IllegalArgumentException("filePurpose is required");
        }
        String normalizedPurpose = filePurpose.trim().toUpperCase(Locale.ROOT);
        if (!SKB_SENSITIVE_FILE_PURPOSES.contains(normalizedPurpose)) {
            throw new IllegalArgumentException("filePurpose must be an SKB sensitive file purpose");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("filePurpose", normalizedPurpose);
        details.put("fileMetadataIncluded", "false");
        details.put("fileContentIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, legalEntityId, brandId, actorUserId,
                        "file.sensitive.downloaded", "FILE_ASSET", fileAssetId)
                .withDetails(jsonDetails(details)));
    }

    @Transactional
    public AuditEvent recordFileDeactivated(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID fileAssetId,
            String filePurpose) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(fileAssetId, "fileAssetId is required");
        if (filePurpose == null || filePurpose.isBlank()) {
            throw new IllegalArgumentException("filePurpose is required");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("filePurpose", filePurpose.trim().toUpperCase(Locale.ROOT));
        details.put("fileMetadataIncluded", "false");
        details.put("fileContentIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, legalEntityId, brandId, actorUserId,
                        "file.deactivated", "FILE_ASSET", fileAssetId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records successful publication of an SKB public-content aggregate. Content bodies, titles,
     * image references, and target URLs are deliberately excluded from the append-only event.
     */
    @Transactional
    public AuditEvent recordPublicContentPublished(
            UUID ikalCompanyId,
            UUID brandId,
            UUID actorUserId,
            UUID contentId,
            String contentResourceType,
            String previousStatus) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(contentId, "contentId is required");
        if (contentResourceType == null || contentResourceType.isBlank()) {
            throw new IllegalArgumentException("contentResourceType is required");
        }
        String normalizedType = contentResourceType.trim().toUpperCase(Locale.ROOT);
        if (!SKB_PUBLIC_CONTENT_RESOURCE_TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException("contentResourceType must be an SKB public content type");
        }
        if (previousStatus == null || previousStatus.isBlank()) {
            throw new IllegalArgumentException("previousStatus is required");
        }
        String normalizedPreviousStatus = previousStatus.trim().toUpperCase(Locale.ROOT);
        if (!normalizedPreviousStatus.matches("[A-Z][A-Z0-9_]{0,63}")) {
            throw new IllegalArgumentException("previousStatus must be a status code, not content");
        }
        if ("PUBLISHED".equals(normalizedPreviousStatus)) {
            throw new IllegalArgumentException("public content must transition to PUBLISHED before it is audited");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("fromStatus", normalizedPreviousStatus);
        details.put("toStatus", "PUBLISHED");
        details.put("contentValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, null, brandId, actorUserId,
                        "content.publication.published", normalizedType, contentId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records a legal-document change using metadata and field names only. Titles, document bodies,
     * and other before/after values must never be placed in the audit details.
     */
    @Transactional
    public AuditEvent recordLegalDocumentChanged(
            UUID ikalCompanyId,
            UUID actorUserId,
            UUID legalDocumentId,
            String legalDocumentType,
            String previousVersion,
            String newVersion,
            Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(legalDocumentId, "legalDocumentId is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        String normalizedType = requireLegalDocumentType(legalDocumentType);
        String normalizedPreviousVersion = requireLegalDocumentVersion(previousVersion, "previousVersion");
        String normalizedNewVersion = requireLegalDocumentVersion(newVersion, "newVersion");

        TreeSet<String> normalizedFields = new TreeSet<>();
        for (String field : changedFields) {
            if (field == null || field.isBlank()
                    || !SKB_LEGAL_DOCUMENT_MUTABLE_FIELDS.contains(field.trim())) {
                throw new IllegalArgumentException(
                        "changedFields must contain only SKB LegalDocument field names");
            }
            normalizedFields.add(field.trim());
        }
        if (normalizedFields.isEmpty()) {
            throw new IllegalArgumentException("at least one changed legal document field is required");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("legalDocumentType", normalizedType);
        details.put("previousVersion", normalizedPreviousVersion);
        details.put("newVersion", normalizedNewVersion);
        details.put("changedFields", String.join(",", normalizedFields));
        details.put("documentValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "content.legal_document.changed", "LEGAL_DOCUMENT", legalDocumentId)
                .withDetails(jsonDetails(details)));
    }

    /** Records a successful administrative account disable with its business reason. */
    @Transactional
    public AuditEvent recordUserDisabled(UUID targetUserId, String reason) {
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("targetUserId", targetUserId.toString());
        details.put("reason", textOrDefault(reason, "<none>"));
        return recordForCurrentUser(
                "security.user.disabled", "USER", targetUserId, jsonDetails(details));
    }

    /** Records a disable with explicit tenant and actor attribution for service-level callers. */
    @Transactional
    public AuditEvent recordUserDisabled(
            UUID ikalCompanyId, UUID actorUserId, UUID targetUserId, String reason) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("targetUserId", targetUserId.toString());
        details.put("reason", textOrDefault(reason, "<none>"));
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "security.user.disabled", "USER", targetUserId)
                .withDetails(jsonDetails(details)));
    }

    /** Records a successful account creation without persisting credentials or user PII. */
    @Transactional
    public AuditEvent recordUserCreated(
            UUID ikalCompanyId,
            UUID actorUserId,
            UUID targetUserId,
            UserType userType,
            String creationMethod) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        Objects.requireNonNull(userType, "userType is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("userType", userType.name());
        details.put("creationMethod", textOrDefault(creationMethod, "UNKNOWN"));
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "security.user.created", "USER", targetUserId)
                .withDetails(jsonDetails(details)));
    }

    /** Records changed user-field names only; field values and identity data are deliberately excluded. */
    @Transactional
    public AuditEvent recordUserUpdated(
            UUID ikalCompanyId,
            UUID actorUserId,
            UUID targetUserId,
            Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        TreeSet<String> safeFieldNames = new TreeSet<>();
        changedFields.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .forEach(safeFieldNames::add);
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changedFields", safeFieldNames.isEmpty() ? "NONE" : String.join(",", safeFieldNames));
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "security.user.updated", "USER", targetUserId)
                .withDetails(jsonDetails(details)));
    }

    /** Records changed company field names only; bilingual names and before/after values are excluded. */
    @Transactional
    public AuditEvent recordCompanyUpdated(
            UUID ikalCompanyId, UUID actorUserId, Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        Set<String> allowedFields = Set.of("nameEn", "nameAr", "timezone", "defaultCurrency");
        TreeSet<String> normalizedFields = new TreeSet<>();
        for (String field : changedFields) {
            if (field == null || !allowedFields.contains(field.trim())) {
                throw new IllegalArgumentException("changedFields must contain only mutable IkalCompany field names");
            }
            normalizedFields.add(field.trim());
        }
        if (normalizedFields.isEmpty()) {
            throw new IllegalArgumentException("at least one changed company field is required");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changedFields", String.join(",", normalizedFields));
        details.put("companyValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "organization.company.updated", "IKAL_COMPANY", ikalCompanyId)
                .withDetails(jsonDetails(details)));
    }

    /** Records LegalEntity field names only; legal, tax, address, and status reason values are excluded. */
    @Transactional
    public AuditEvent recordLegalEntityUpdated(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID actorUserId,
            Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(legalEntityId, "legalEntityId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        Set<String> allowedFields = Set.of(
                "legalNameEn",
                "legalNameAr",
                "vatRegistrationNumber",
                "nationalAddress",
                "city",
                "countryCode",
                "status");
        TreeSet<String> normalizedFields = new TreeSet<>();
        for (String field : changedFields) {
            if (field == null || !allowedFields.contains(field.trim())) {
                throw new IllegalArgumentException("changedFields contains an unsupported LegalEntity field");
            }
            normalizedFields.add(field.trim());
        }
        if (normalizedFields.isEmpty()) {
            throw new IllegalArgumentException("at least one changed LegalEntity field is required");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changedFields", String.join(",", normalizedFields));
        details.put("legalEntityValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId,
                        legalEntityId,
                        actorUserId,
                        "legal_entity.updated",
                        "LEGAL_ENTITY",
                        legalEntityId)
                .withDetails(jsonDetails(details)));
    }

    /** Records Brand field names only; names, descriptions, links, and lifecycle reasons are excluded. */
    @Transactional
    public AuditEvent recordBrandUpdated(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        Set<String> allowedFields = Set.of(
                "legalEntityId",
                "nameEn",
                "nameAr",
                "brandType",
                "positioning",
                "descriptionEn",
                "descriptionAr",
                "status");
        TreeSet<String> normalizedFields = new TreeSet<>();
        for (String field : changedFields) {
            if (field == null || !allowedFields.contains(field.trim())) {
                throw new IllegalArgumentException("changedFields contains an unsupported Brand field");
            }
            normalizedFields.add(field.trim());
        }
        if (normalizedFields.isEmpty()) {
            throw new IllegalArgumentException("at least one changed Brand field is required");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changedFields", String.join(",", normalizedFields));
        details.put("brandValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId,
                        legalEntityId,
                        brandId,
                        actorUserId,
                        "brand.updated",
                        "BRAND",
                        brandId)
                .withDetails(jsonDetails(details)));
    }

    /** Records changed MenuItem field names only; customer-facing content values are excluded. */
    @Transactional
    public AuditEvent recordMenuItemUpdated(
            UUID ikalCompanyId,
            UUID brandId,
            UUID menuItemId,
            UUID actorUserId,
            Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        Set<String> allowedFields = Set.of(
                "menuCategoryId", "productId", "productVariantId", "displayNameEn", "displayNameAr",
                "descriptionEn", "descriptionAr", "imageFileId", "estimatedPrepMinutes",
                "preparationStation", "caloriesKcal", "kitchenRoutingKey");
        TreeSet<String> normalizedFields = new TreeSet<>();
        for (String field : changedFields) {
            if (field == null || !allowedFields.contains(field.trim())) {
                throw new IllegalArgumentException(
                        "changedFields contains an unsupported MenuItem field");
            }
            normalizedFields.add(field.trim());
        }
        if (normalizedFields.isEmpty()) {
            throw new IllegalArgumentException("at least one changed MenuItem field is required");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changedFields", String.join(",", normalizedFields));
        details.put("menuItemValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, null, brandId, actorUserId,
                        "menu.item.updated", "MENU_ITEM", menuItemId)
                .withDetails(jsonDetails(details)));
    }

    /** Records Outlet field names only; names, addresses, coordinates, links, and reasons are excluded. */
    @Transactional
    public AuditEvent recordOutletUpdated(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID outletId,
            UUID actorUserId,
            Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(outletId, "outletId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        Set<String> allowedFields = Set.of(
                "legalEntityId",
                "nameEn",
                "nameAr",
                "outletType",
                "city",
                "addressEn",
                "addressAr",
                "latitude",
                "longitude",
                "status");
        TreeSet<String> normalizedFields = new TreeSet<>();
        for (String field : changedFields) {
            if (field == null || !allowedFields.contains(field.trim())) {
                throw new IllegalArgumentException("changedFields contains an unsupported Outlet field");
            }
            normalizedFields.add(field.trim());
        }
        if (normalizedFields.isEmpty()) {
            throw new IllegalArgumentException("at least one changed Outlet field is required");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changedFields", String.join(",", normalizedFields));
        details.put("outletValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId,
                        legalEntityId,
                        brandId,
                        actorUserId,
                        "outlet.updated",
                        "OUTLET",
                        outletId)
                .withDetails(jsonDetails(details)));
    }

    /** Records Kitchen field names only; names, capacity values, and lifecycle reasons are excluded. */
    @Transactional
    public AuditEvent recordKitchenUpdated(
            UUID ikalCompanyId,
            UUID kitchenId,
            UUID actorUserId,
            Collection<String> changedFields) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(kitchenId, "kitchenId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(changedFields, "changedFields are required");
        Set<String> allowedFields = Set.of("nameEn", "nameAr", "kitchenType", "capacityLevel", "status");
        TreeSet<String> normalizedFields = new TreeSet<>();
        for (String field : changedFields) {
            if (field == null || !allowedFields.contains(field.trim())) {
                throw new IllegalArgumentException("changedFields contains an unsupported Kitchen field");
            }
            normalizedFields.add(field.trim());
        }
        if (normalizedFields.isEmpty()) {
            throw new IllegalArgumentException("at least one changed Kitchen field is required");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changedFields", String.join(",", normalizedFields));
        details.put("kitchenValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId,
                        null,
                        actorUserId,
                        "kitchen.updated",
                        "KITCHEN",
                        kitchenId)
                .withDetails(jsonDetails(details)));
    }

    @Transactional
    public AuditEvent recordExport(String resourceType, UUID resourceId) {
        return recordForCurrentUser("audit.export", resourceType, resourceId, null);
    }

    /** Records a completed bulk export without retaining rows, filter values, or file locations. */
    @Transactional
    public AuditEvent recordBulkExport(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID exportId,
            String datasetCode,
            String format,
            long recordCount) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(exportId, "exportId is required");
        String normalizedDataset = requireCode(datasetCode, "datasetCode");
        String normalizedFormat = requireCode(format, "format");
        if (!BULK_EXPORT_FORMATS.contains(normalizedFormat)) {
            throw new IllegalArgumentException("format must be a supported bulk export format");
        }
        if (recordCount < 0) {
            throw new IllegalArgumentException("recordCount must not be negative");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("datasetCode", normalizedDataset);
        details.put("format", normalizedFormat);
        details.put("recordCount", Long.toString(recordCount));
        details.put("exportedDataIncluded", "false");
        details.put("filterValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, legalEntityId, brandId, actorUserId,
                        "audit.bulk_export", "BULK_EXPORT", exportId)
                .withDetails(jsonDetails(details)));
    }

    @Transactional
    public AuditEvent recordRoleChange(UUID targetUserId, UUID roleId, String changeType) {
        Objects.requireNonNull(roleId, "roleId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changeType", changeType == null || changeType.isBlank() ? "role.changed" : changeType);
        details.put("roleId", roleId.toString());
        details.put("targetUserId", targetUserId == null ? "<none>" : targetUserId.toString());
        return recordForCurrentUser("security.role.changed", "ROLE", roleId, jsonDetails(details));
    }

    /** Records a successful company-scoped role assignment with explicit actor attribution. */
    @Transactional
    public AuditEvent recordRoleAssigned(
            UUID ikalCompanyId, UUID actorUserId, UUID targetUserId, UUID roleId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        Objects.requireNonNull(roleId, "roleId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changeType", "user.role.assigned");
        details.put("roleId", roleId.toString());
        details.put("targetUserId", targetUserId.toString());
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "security.role.changed", "ROLE", roleId)
                .withDetails(jsonDetails(details)));
    }

    @Transactional
    public AuditEvent recordScopeChange(UUID targetUserId, UUID accessScopeId, String changeType) {
        Objects.requireNonNull(accessScopeId, "accessScopeId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changeType", changeType == null || changeType.isBlank() ? "scope.changed" : changeType);
        details.put("accessScopeId", accessScopeId.toString());
        details.put("targetUserId", targetUserId == null ? "<none>" : targetUserId.toString());
        return recordForCurrentUser("security.scope.changed", "ACCESS_SCOPE", accessScopeId, jsonDetails(details));
    }

    /** Records a successful company-scoped role removal. Identifiers only; no PII. */
    @Transactional
    public AuditEvent recordRoleRemoved(
            UUID ikalCompanyId, UUID actorUserId, UUID targetUserId, UUID roleId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        Objects.requireNonNull(roleId, "roleId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changeType", "user.role.removed");
        details.put("roleId", roleId.toString());
        details.put("targetUserId", targetUserId.toString());
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "security.role.changed", "ROLE", roleId)
                .withDetails(jsonDetails(details)));
    }

    /** Records a successful company-scoped access-scope assignment with explicit actor attribution. */
    @Transactional
    public AuditEvent recordScopeAssigned(
            UUID ikalCompanyId, UUID actorUserId, UUID targetUserId, UUID accessScopeId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        Objects.requireNonNull(accessScopeId, "accessScopeId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changeType", "user.scope.assigned");
        details.put("accessScopeId", accessScopeId.toString());
        details.put("targetUserId", targetUserId.toString());
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "security.scope.changed", "ACCESS_SCOPE", accessScopeId)
                .withDetails(jsonDetails(details)));
    }

    /** Records a successful company-scoped access-scope removal. Identifiers only; no PII. */
    @Transactional
    public AuditEvent recordScopeRemoved(
            UUID ikalCompanyId, UUID actorUserId, UUID targetUserId, UUID accessScopeId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        Objects.requireNonNull(accessScopeId, "accessScopeId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changeType", "user.scope.removed");
        details.put("accessScopeId", accessScopeId.toString());
        details.put("targetUserId", targetUserId.toString());
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "security.scope.changed", "ACCESS_SCOPE", accessScopeId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records administrative revoke-all of a target user's refresh sessions. Count and user id
     * only; token hashes and contact data are excluded.
     */
    @Transactional
    public AuditEvent recordSessionsRevoked(UUID targetUserId, int revokedRefreshTokens) {
        Objects.requireNonNull(targetUserId, "targetUserId is required");
        if (revokedRefreshTokens < 0) {
            throw new IllegalArgumentException("revokedRefreshTokens must be non-negative");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("targetUserId", targetUserId.toString());
        details.put("revokedRefreshTokens", Integer.toString(revokedRefreshTokens));
        return recordForCurrentUser(
                "security.session.revoked", "USER", targetUserId, jsonDetails(details));
    }

    /**
     * Records an actual menu-item price change. Monetary values are validated and normalized to
     * the SKB numeric(19,4) representation before entering the append-only audit event.
     */
    @Transactional
    public AuditEvent recordMenuPriceChanged(
            UUID ikalCompanyId,
            UUID brandId,
            UUID actorUserId,
            UUID menuItemPriceId,
            UUID menuItemId,
            BigDecimal previousPrice,
            BigDecimal newPrice,
            String currency) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(menuItemPriceId, "menuItemPriceId is required");
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        BigDecimal normalizedPrevious = MoneyValues.requireNonNegative(previousPrice);
        BigDecimal normalizedNew = MoneyValues.requireNonNegative(newPrice);
        if (MoneyValues.amountsEqual(normalizedPrevious, normalizedNew)) {
            throw new IllegalArgumentException("menu price must actually change before it is audited");
        }
        String normalizedCurrency = Currencies.requireValidIso(currency);

        Map<String, String> details = new LinkedHashMap<>();
        details.put("menuItemId", menuItemId.toString());
        details.put("previousPrice", normalizedPrevious.toPlainString());
        details.put("newPrice", normalizedNew.toPlainString());
        details.put("currency", normalizedCurrency);
        return record(AuditCommand.of(
                        ikalCompanyId, null, brandId, actorUserId,
                        "menu.price.changed", "MENU_ITEM_PRICE", menuItemPriceId)
                .withDetails(jsonDetails(details)));
    }

    /** Records branch availability state changes without storing unavailability reason text. */
    @Transactional
    public AuditEvent recordMenuAvailabilityChanged(
            UUID ikalCompanyId,
            UUID brandId,
            UUID actorUserId,
            UUID availabilityId,
            UUID menuItemId,
            UUID outletId,
            Boolean previousAvailable,
            boolean newAvailable,
            boolean reasonsChanged) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(availabilityId, "availabilityId is required");
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        Objects.requireNonNull(outletId, "outletId is required");
        if (previousAvailable != null && previousAvailable == newAvailable && !reasonsChanged) {
            throw new IllegalArgumentException("availability state or reasons must change");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("menuItemId", menuItemId.toString());
        details.put("outletId", outletId.toString());
        details.put("previousAvailable",
                previousAvailable == null ? "NOT_CONFIGURED" : previousAvailable.toString());
        details.put("newAvailable", Boolean.toString(newAvailable));
        details.put("unavailabilityReasonsChanged", Boolean.toString(reasonsChanged));
        details.put("unavailabilityReasonsIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, null, brandId, actorUserId,
                        "menu.availability.changed", "BRANCH_AVAILABILITY", availabilityId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records a successful transition of an order to the SKB {@code CANCELLED} state. This audit
     * complements the future append-only OrderStatusHistory record and must be called only after
     * the authoritative order transition succeeds.
     */
    @Transactional
    public AuditEvent recordOrderCancelled(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID orderId,
            String previousStatus,
            String reason) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(orderId, "orderId is required");
        if (previousStatus == null || previousStatus.isBlank()) {
            throw new IllegalArgumentException("previousStatus is required");
        }
        String normalizedPreviousStatus = previousStatus.trim().toUpperCase(Locale.ROOT);
        if (!SKB_ORDER_STATUSES.contains(normalizedPreviousStatus)) {
            throw new IllegalArgumentException("previousStatus must be an SKB order status");
        }
        if ("CANCELLED".equals(normalizedPreviousStatus)) {
            throw new IllegalArgumentException("order must transition to CANCELLED before it is audited");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("cancellation reason is required");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("fromStatus", normalizedPreviousStatus);
        details.put("toStatus", "CANCELLED");
        details.put("reason", SensitiveLogSanitizer.redactAuthenticationSecrets(reason.trim()));
        return record(AuditCommand.of(
                        ikalCompanyId, legalEntityId, brandId, actorUserId,
                        "order.cancelled", "ORDER", orderId)
                .withDetails(jsonDetails(details)));
    }

    /** Records one authoritative, metadata-only order lifecycle transition. */
    @Transactional
    public AuditEvent recordOrderStatusChanged(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID orderId,
            String previousStatus,
            String newStatus,
            String transitionSource) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(orderId, "orderId is required");
        String normalizedPrevious = requireOrderStatus(previousStatus, "previousStatus");
        String normalizedNew = requireOrderStatus(newStatus, "newStatus");
        if (normalizedPrevious.equals(normalizedNew)) {
            throw new IllegalArgumentException("order status must actually change before it is audited");
        }
        String normalizedSource = requireCode(transitionSource, "transitionSource");

        Map<String, String> details = new LinkedHashMap<>();
        details.put("fromStatus", normalizedPrevious);
        details.put("toStatus", normalizedNew);
        details.put("transitionSource", normalizedSource);
        details.put("sensitiveValuesIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, legalEntityId, brandId, actorUserId,
                        "order.status.changed", "ORDER", orderId)
                .withDetails(jsonDetails(details)));
    }

    /** Records the order-level request before any provider-specific refund processing begins. */
    @Transactional
    public AuditEvent recordOrderRefundRequested(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID orderId,
            String previousStatus,
            String requestSource) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(orderId, "orderId is required");
        String normalizedPrevious = requireOrderStatus(previousStatus, "previousStatus");
        if (!"COMPLETED".equals(normalizedPrevious)) {
            throw new IllegalArgumentException(
                    "refund request audit requires previousStatus COMPLETED");
        }
        String normalizedSource = requireCode(requestSource, "requestSource");

        Map<String, String> details = new LinkedHashMap<>();
        details.put("fromStatus", normalizedPrevious);
        details.put("toStatus", "REFUND_REQUESTED");
        details.put("requestSource", normalizedSource);
        details.put("paymentDataIncluded", "false");
        details.put("providerPayloadIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, legalEntityId, brandId, actorUserId,
                        "order.refund.requested", "ORDER", orderId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records an authorized refund lifecycle action. The future PaymentService must invoke this
     * only after its permission check and authoritative state transition/provider operation
     * succeeds; raw provider payloads and payment credentials are deliberately excluded.
     */
    @Transactional
    public AuditEvent recordRefundAction(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID orderId,
            UUID paymentId,
            String refundAction,
            BigDecimal amount,
            String currency,
            String reason) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(paymentId, "paymentId is required");
        if (refundAction == null || refundAction.isBlank()) {
            throw new IllegalArgumentException("refundAction is required");
        }
        String normalizedAction = refundAction.trim().toUpperCase(Locale.ROOT);
        if (!REFUND_AUDIT_ACTIONS.contains(normalizedAction)) {
            throw new IllegalArgumentException("refundAction is not supported");
        }
        BigDecimal normalizedAmount = MoneyValues.requireNonNegative(amount);
        if (normalizedAmount.signum() == 0) {
            throw new IllegalArgumentException("refund amount must be greater than zero");
        }
        String normalizedCurrency = Currencies.requireValidIso(currency);

        Map<String, String> details = new LinkedHashMap<>();
        details.put("refundAction", normalizedAction);
        details.put("orderId", orderId.toString());
        details.put("amount", normalizedAmount.toPlainString());
        details.put("currency", normalizedCurrency);
        details.put("reason", reason == null || reason.isBlank()
                ? "<none>"
                : SensitiveLogSanitizer.redactAuthenticationSecrets(reason.trim()));
        return record(AuditCommand.of(
                        ikalCompanyId, legalEntityId, brandId, actorUserId,
                        "payment.refund." + normalizedAction.toLowerCase(Locale.ROOT), "PAYMENT", paymentId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records an authoritative payment status transition. Actor may be null for verified webhook
     * or system transitions; raw webhook/provider payloads and payment credentials are excluded.
     */
    @Transactional
    public AuditEvent recordPaymentStatusChanged(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            UUID orderId,
            UUID paymentId,
            String previousStatus,
            String newStatus,
            String transitionSource,
            String reason) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(paymentId, "paymentId is required");
        String normalizedPrevious = requirePaymentStatus(previousStatus, "previousStatus");
        String normalizedNew = requirePaymentStatus(newStatus, "newStatus");
        if (normalizedPrevious.equals(normalizedNew)) {
            throw new IllegalArgumentException("payment status must actually change before it is audited");
        }
        if (!SKB_PAYMENT_STATUS_TRANSITIONS.contains(
                normalizedPrevious + "->" + normalizedNew)) {
            throw new IllegalArgumentException("payment status transition is not supported");
        }
        if (transitionSource == null || transitionSource.isBlank()) {
            throw new IllegalArgumentException("transitionSource is required");
        }
        String normalizedSource = transitionSource.trim().toUpperCase(Locale.ROOT);
        if (!PAYMENT_STATUS_SOURCES.contains(normalizedSource)) {
            throw new IllegalArgumentException("transitionSource is not supported");
        }
        if (actorUserId == null && "API".equals(normalizedSource)) {
            throw new IllegalArgumentException("actorUserId is required for API payment transitions");
        }
        if (actorUserId != null && "WEBHOOK".equals(normalizedSource)) {
            throw new IllegalArgumentException(
                    "actorUserId must be absent for webhook payment transitions");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("orderId", orderId.toString());
        details.put("fromStatus", normalizedPrevious);
        details.put("toStatus", normalizedNew);
        details.put("transitionSource", normalizedSource);
        details.put("reason", reason == null || reason.isBlank()
                ? "<none>"
                : SensitiveLogSanitizer.redactAuthenticationSecrets(reason.trim()));
        return record(AuditCommand.of(
                        ikalCompanyId, legalEntityId, brandId, actorUserId,
                        "payment.status.changed", "PAYMENT", paymentId)
                .withDetails(jsonDetails(details)));
    }

    /** Records complaint reply metadata only; the customer-sensitive reply body is never audited. */
    @Transactional
    public AuditEvent recordComplaintReplied(
            UUID ikalCompanyId,
            UUID brandId,
            UUID actorUserId,
            UUID complaintId,
            String previousStatus,
            String newStatus,
            boolean customerVisible) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(complaintId, "complaintId is required");
        String normalizedPrevious = requireComplaintStatus(previousStatus, "previousStatus");
        String normalizedNew = requireComplaintStatus(newStatus, "newStatus");
        if (!OPEN_COMPLAINT_STATUSES.contains(normalizedPrevious)
                || !OPEN_COMPLAINT_STATUSES.contains(normalizedNew)) {
            throw new IllegalArgumentException("complaint replies require non-terminal complaint statuses");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("fromStatus", normalizedPrevious);
        details.put("toStatus", normalizedNew);
        details.put("customerVisible", Boolean.toString(customerVisible));
        details.put("replyContentIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, null, brandId, actorUserId,
                        "complaint.replied", "COMPLAINT", complaintId)
                .withDetails(jsonDetails(details)));
    }

    /** Records a controlled complaint transition to RESOLVED, REJECTED, or final CLOSED. */
    @Transactional
    public AuditEvent recordComplaintClosed(
            UUID ikalCompanyId,
            UUID brandId,
            UUID actorUserId,
            UUID complaintId,
            String previousStatus,
            String closureStatus,
            String reason) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(complaintId, "complaintId is required");
        String normalizedPrevious = requireComplaintStatus(previousStatus, "previousStatus");
        String normalizedClosure = requireComplaintStatus(closureStatus, "closureStatus");
        if ("CLOSED".equals(normalizedPrevious)) {
            throw new IllegalArgumentException("already closed complaint cannot be closed again");
        }
        if (!CLOSED_COMPLAINT_STATUSES.contains(normalizedClosure)) {
            throw new IllegalArgumentException(
                    "closureStatus must be RESOLVED or REJECTED, or CLOSED");
        }
        if (normalizedPrevious.equals(normalizedClosure)) {
            throw new IllegalArgumentException(
                    "complaint status must actually change before closure is audited");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("complaint closure reason is required");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("fromStatus", normalizedPrevious);
        details.put("toStatus", normalizedClosure);
        details.put("reason", SensitiveLogSanitizer.redactAuthenticationSecrets(reason.trim()));
        return record(AuditCommand.of(
                        ikalCompanyId, null, brandId, actorUserId,
                        "complaint.closed", "COMPLAINT", complaintId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records an approved reopen of a resolved or rejected complaint into IN_REVIEW.
     * Complaint text and reply bodies are never audited.
     */
    @Transactional
    public AuditEvent recordComplaintReopened(
            UUID ikalCompanyId,
            UUID brandId,
            UUID actorUserId,
            UUID complaintId,
            String previousStatus,
            String newStatus,
            String reason) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(complaintId, "complaintId is required");
        String normalizedPrevious = requireComplaintStatus(previousStatus, "previousStatus");
        String normalizedNew = requireComplaintStatus(newStatus, "newStatus");
        if (!Set.of("RESOLVED", "REJECTED").contains(normalizedPrevious)) {
            throw new IllegalArgumentException("only resolved or rejected complaints can be reopened");
        }
        if (!"IN_REVIEW".equals(normalizedNew)) {
            throw new IllegalArgumentException("reopen target status must be IN_REVIEW");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("complaint reopen reason is required");
        }
        Map<String, String> details = new LinkedHashMap<>();
        details.put("fromStatus", normalizedPrevious);
        details.put("toStatus", normalizedNew);
        details.put("reason", SensitiveLogSanitizer.redactAuthenticationSecrets(reason.trim()));
        details.put("complaintTextIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, null, brandId, actorUserId,
                        "complaint.reopened", "COMPLAINT", complaintId)
                .withDetails(jsonDetails(details)));
    }

    /**
     * Records job-application workflow metadata only. Applicant PII, CV/file references, cover
     * letters, interview notes, and rejection commentary are deliberately excluded.
     */
    @Transactional
    public AuditEvent recordJobApplicationStatusChanged(
            UUID ikalCompanyId,
            UUID actorUserId,
            UUID jobApplicationId,
            UUID jobPostId,
            String previousStatus,
            String newStatus) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(jobApplicationId, "jobApplicationId is required");
        Objects.requireNonNull(jobPostId, "jobPostId is required");
        String normalizedPrevious = requireJobApplicationStatus(previousStatus, "previousStatus");
        String normalizedNew = requireJobApplicationStatus(newStatus, "newStatus");
        if (normalizedPrevious.equals(normalizedNew)) {
            throw new IllegalArgumentException("job application status must actually change before it is audited");
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.put("jobPostId", jobPostId.toString());
        details.put("fromStatus", normalizedPrevious);
        details.put("toStatus", normalizedNew);
        details.put("sensitiveApplicantDataIncluded", "false");
        return record(AuditCommand.of(
                        ikalCompanyId, null, actorUserId,
                        "recruitment.application.status.changed", "JOB_APPLICATION", jobApplicationId)
                .withDetails(jsonDetails(details)));
    }

    @Transactional
    public AuditEvent recordIntegrationAction(String integrationName, UUID resourceId, String action) {
        String resolvedIntegrationName = textOrDefault(integrationName, "integration");
        String resolvedAction = textOrDefault(action, "<none>");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("integrationName", resolvedIntegrationName);
        details.put("integrationAction", resolvedAction);
        return recordForCurrentUser(
                "audit.integration.action",
                resolvedIntegrationName,
                resourceId,
                jsonDetails(details));
    }

    private AuditEvent recordForCurrentUser(String action, String resourceType, UUID resourceId, String detailsJson) {
        Optional<RequestContext> context = contextProvider.current();
        CurrentUser user = context.map(RequestContext::currentUser).orElse(null);
        UUID ikalCompanyId = context.map(RequestContext::ikalCompanyId).orElse(user == null ? null : user.ikalCompanyId());
        UUID legalEntityId = context.map(RequestContext::legalEntityId).orElse(null);
        UUID actorUserId = user == null ? null : user.userId();

        return record(new AuditCommand(ikalCompanyId, legalEntityId, actorUserId, action, resourceType, resourceId, detailsJson));
    }

    private static UUID resolveActorUserId(AuditCommand command, Optional<RequestContext> context) {
        if (command.actorUserId() != null) {
            return command.actorUserId();
        }
        return context.map(RequestContext::currentUser).map(CurrentUser::userId).orElse(null);
    }

    private static UUID legalEntityId(RequiredScope scope) {
        return scope.type() == ScopeType.LEGAL_ENTITY ? scope.resourceId() : null;
    }

    private static UUID brandId(RequiredScope scope) {
        return scope != null && scope.type() == ScopeType.BRAND ? scope.resourceId() : null;
    }

    private static String jsonDetails(Map<String, String> details) {
        Map<String, String> orderedDetails = new LinkedHashMap<>(details);
        try {
            return OBJECT_MAPPER.writeValueAsString(orderedDetails);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize audit details", exception);
        }
    }

    private static String textOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static String requirePaymentStatus(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!SKB_PAYMENT_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException(fieldName + " must be an SKB payment status");
        }
        return normalized;
    }

    private static String requireOrderStatus(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!SKB_ORDER_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException(fieldName + " must be an SKB order status");
        }
        return normalized;
    }

    private static String requireComplaintStatus(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!SKB_COMPLAINT_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException(fieldName + " must be an SKB complaint status");
        }
        return normalized;
    }

    private static String requireJobApplicationStatus(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!SKB_JOB_APPLICATION_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException(fieldName + " must be an SKB job application status");
        }
        return normalized;
    }

    private static String requireLegalDocumentType(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("legalDocumentType is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!SKB_LEGAL_DOCUMENT_TYPES.contains(normalized)) {
            throw new IllegalArgumentException("legalDocumentType must be an SKB legal document type");
        }
        return normalized;
    }

    private static String requireLegalDocumentVersion(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        String normalized = value.trim();
        if (!normalized.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")) {
            throw new IllegalArgumentException(fieldName + " must be a version identifier, not content");
        }
        return normalized;
    }

    private static String requireCode(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z][A-Z0-9_]{0,63}")) {
            throw new IllegalArgumentException(fieldName + " must be a code, not data");
        }
        return normalized;
    }
}
