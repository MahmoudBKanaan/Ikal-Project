package com.ikal.ops.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.domain.AuditEvent;
import com.ikal.ops.audit.repository.AuditEventRepository;
import com.ikal.ops.audit.service.PermissionDeniedRiskService;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.UserType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mock
    private AuditEventRepository repository;

    @Mock
    private RequestContextProvider contextProvider;

    @Mock
    private PermissionDeniedRiskService permissionDeniedRiskService;

    @Test
    void recordsValidatedOrderStatusTransitionWithoutSensitiveValues() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordOrderStatusChanged(companyId, legalEntityId, brandId, actorId, orderId,
                " preparing ", "ready", " management ");

        AuditEvent event = capturedEvent();
        assertThat(event.getAction()).isEqualTo("order.status.changed");
        assertThat(event.getResourceType()).isEqualTo("ORDER");
        assertThat(event.getResourceId()).isEqualTo(orderId);
        Map<String, String> details = OBJECT_MAPPER.readValue(
                event.getDetailsJson(), new TypeReference<>() { });
        assertThat(details)
                .hasSize(4)
                .containsEntry("fromStatus", "PREPARING")
                .containsEntry("toStatus", "READY")
                .containsEntry("transitionSource", "MANAGEMENT")
                .containsEntry("sensitiveValuesIncluded", "false");
    }

    @Test
    void rejectsInvalidAndNoOpOrderStatusAudits() {
        AuditService service = new AuditService(
                repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordOrderStatusChanged(
                        companyId, null, brandId, actorId, orderId,
                        "READY", "READY", "MANAGEMENT"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must actually change");
        assertThatThrownBy(() -> service.recordOrderStatusChanged(
                        companyId, null, brandId, actorId, orderId,
                        "UNKNOWN", "READY", "MANAGEMENT"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB order status");
        assertThatThrownBy(() -> service.recordOrderStatusChanged(
                        companyId, null, brandId, actorId, orderId,
                        "READY", "COMPLETED", "customer note"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be a code");
        verify(repository, never()).save(any());
    }

    @Test
    void recordsOrderRefundRequestWithoutPaymentOrProviderData() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordOrderRefundRequested(
                companyId, null, brandId, actorId, orderId, " completed ", " management ");

        AuditEvent event = capturedEvent();
        assertThat(event.getAction()).isEqualTo("order.refund.requested");
        assertThat(event.getResourceType()).isEqualTo("ORDER");
        assertThat(event.getResourceId()).isEqualTo(orderId);
        Map<String, String> details = OBJECT_MAPPER.readValue(
                event.getDetailsJson(), new TypeReference<>() { });
        assertThat(details)
                .hasSize(5)
                .containsEntry("fromStatus", "COMPLETED")
                .containsEntry("toStatus", "REFUND_REQUESTED")
                .containsEntry("requestSource", "MANAGEMENT")
                .containsEntry("paymentDataIncluded", "false")
                .containsEntry("providerPayloadIncluded", "false")
                .doesNotContainKeys("paymentId", "amount", "credentials", "rawPayload");
    }

    @Test
    void rejectsRefundRequestAuditFromNonCompletedOrder() {
        AuditService service = new AuditService(
                repository, contextProvider, permissionDeniedRiskService);

        assertThatThrownBy(() -> service.recordOrderRefundRequested(
                        UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                        UUID.randomUUID(), "READY", "MANAGEMENT"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("previousStatus COMPLETED");
        verify(repository, never()).save(any());
    }

    @Test
    void recordsCommandAndEnrichesEventFromRequestContext() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        RequestContext context = RequestContext
                .forUser(requestId, "en", " 10.0.0.1 ", " Ikal Web/1.0 ", user)
                .withCorrelationId(" upstream-chain-9 ")
                .withLegalEntity(legalEntityId);
        AuditService service = serviceWithContext(context);

        service.record(AuditCommand.of(null, null, null, " orders.order.read ", " order ", resourceId)
                .withDetails(" {\"reason\":\"sensitive_read\"} "));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("orders.order.read");
        assertThat(event.getResourceType()).isEqualTo("order");
        assertThat(event.getResourceId()).isEqualTo(resourceId);
        assertThat(event.getIpAddress()).isEqualTo("10.0.0.1");
        assertThat(event.getUserAgent()).isEqualTo("Ikal Web/1.0");
        assertThat(event.getRequestId()).isEqualTo(requestId);
        assertThat(event.getCorrelationId()).isEqualTo("upstream-chain-9");
        assertThat(event.getDetailsJson()).isEqualTo("{\"reason\":\"sensitive_read\"}");
    }

    @Test
    void masksSensitiveDetailsBeforeRepositorySave() {
        AuditService service = serviceWithoutContext();

        service.record(AuditCommand.of(
                        UUID.randomUUID(), null, null, "security.credential.changed", "USER", UUID.randomUUID())
                .withDetails("{\"password\":\"raw-password\",\"refreshToken\":\"raw-token\",\"result\":\"success\"}"));

        AuditEvent event = capturedEvent();
        assertThat(event.getDetailsJson())
                .contains("\"password\":\"[REDACTED]\"")
                .contains("\"refreshToken\":\"[REDACTED]\"")
                .contains("\"result\":\"success\"")
                .doesNotContain("raw-password", "raw-token");
    }

    @Test
    void recordsPermissionDeniedWithUserScopeAndJsonDetails() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithoutContext();

        service.recordPermissionDenied(user, "orders.order.create", RequiredScope.outlet(outletId));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isNull();
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("security.permission.denied");
        assertThat(event.getResourceType()).isEqualTo("OUTLET");
        assertThat(event.getResourceId()).isEqualTo(outletId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("permissionCode", "orders.order.create")
                .containsEntry("scopeType", "OUTLET")
                .containsEntry("scopeId", outletId.toString())
                .containsEntry("actorPresent", "true");
        verify(permissionDeniedRiskService).evaluate(user);
    }

    @Test
    void recordsBrandIdForBrandScopedPermissionDenial() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithoutContext();

        service.recordPermissionDenied(user, "brand.manage", RequiredScope.brand(brandId));

        AuditEvent event = capturedEvent();
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getLegalEntityId()).isNull();
        assertThat(event.getResourceId()).isEqualTo(brandId);
    }

    @Test
    void recordsPermissionDeniedWithFallbackContextWhenUserOrScopeIsMissing() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        RequestContext context = RequestContext
                .forUser(UUID.randomUUID(), "en", user)
                .withLegalEntity(legalEntityId);
        AuditService service = serviceWithContext(context);

        service.recordPermissionDenied(null, null, null);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("security.permission.denied");
        assertThat(event.getResourceType()).isEqualTo("UNKNOWN");
        assertThat(event.getResourceId()).isNull();

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("permissionCode", "<none>")
                .containsEntry("scopeType", "UNKNOWN")
                .containsEntry("scopeId", "<none>")
                .containsEntry("actorPresent", "true");
    }

    @Test
    void recordsCeoBroadAccessWithActorScopeAndPermissionDetails() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID ceoId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser ceo = new CurrentUser(
                ceoId, companyId, "ceo-subject", Set.of("ikal.ceo", "brand.read"), Set.of());
        AuditService service = serviceWithoutContext();

        service.recordCeoBroadAccess(ceo, "brand.read", RequiredScope.brand(brandId));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(ceoId);
        assertThat(event.getAction()).isEqualTo("security.ceo.broad_access");
        assertThat(event.getResourceType()).isEqualTo("BRAND");
        assertThat(event.getResourceId()).isEqualTo(brandId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("permissionCode", "brand.read")
                .containsEntry("scopeType", "BRAND")
                .containsEntry("scopeId", brandId.toString())
                .containsEntry("accessBasis", "CEO_BROAD_SCOPE");
    }

    @Test
    void recordsSensitiveWriteForCurrentUserContext() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordSensitiveWrite("payroll_run", resourceId);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("audit.sensitive.write");
        assertThat(event.getResourceType()).isEqualTo("payroll_run");
        assertThat(event.getResourceId()).isEqualTo(resourceId);
    }

    @Test
    void recordsSensitiveFileDownloadWithoutFileMetadataOrContent() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID fileAssetId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordSensitiveFileDownloaded(
                companyId, legalEntityId, brandId, actorUserId, fileAssetId, " employee_document ");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("file.sensitive.downloaded");
        assertThat(event.getResourceType()).isEqualTo("FILE_ASSET");
        assertThat(event.getResourceId()).isEqualTo(fileAssetId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("filePurpose", "EMPLOYEE_DOCUMENT")
                .containsEntry("fileMetadataIncluded", "false")
                .containsEntry("fileContentIncluded", "false")
                .doesNotContainKeys(
                        "originalFilename", "safeDisplayFilename", "storageKey", "downloadUrl",
                        "signedUrl", "contentType", "content", "documentContent", "cvContent");
    }

    @Test
    void recordsFileDeactivationWithoutFilenameStorageKeyOrContent() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID fileAssetId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordFileDeactivated(
                companyId, null, null, actorUserId, fileAssetId, "employee_document");

        AuditEvent event = capturedEvent();
        assertThat(event.getAction()).isEqualTo("file.deactivated");
        assertThat(event.getResourceType()).isEqualTo("FILE_ASSET");
        assertThat(event.getResourceId()).isEqualTo(fileAssetId);
        Map<String, String> details = OBJECT_MAPPER.readValue(
                event.getDetailsJson(), new TypeReference<>() {});
        assertThat(details)
                .containsEntry("filePurpose", "EMPLOYEE_DOCUMENT")
                .containsEntry("fileMetadataIncluded", "false")
                .containsEntry("fileContentIncluded", "false")
                .doesNotContainKeys("originalFilename", "storageKey", "signedUrl", "content");
    }

    @Test
    void acceptsEverySkbSensitiveFilePurpose() {
        AuditService service = serviceWithoutContext();

        for (String purpose : Set.of(
                "CV", "EMPLOYEE_DOCUMENT", "LEGAL_ENTITY_CERTIFICATE", "COMPLAINT_ATTACHMENT")) {
            service.recordSensitiveFileDownloaded(
                    UUID.randomUUID(), null, null, UUID.randomUUID(), UUID.randomUUID(), purpose);
        }

        verify(repository, org.mockito.Mockito.times(4)).save(any());
    }

    @Test
    void rejectsNonSensitiveOrMissingFilePurposeWithoutAuditWrite() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID fileAssetId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordSensitiveFileDownloaded(
                        companyId, null, null, actorUserId, fileAssetId, "MENU_IMAGE"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB sensitive file purpose");
        assertThatThrownBy(() -> service.recordSensitiveFileDownloaded(
                        companyId, null, null, actorUserId, fileAssetId, " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("filePurpose is required");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsPublicContentPublicationWithoutContentValues() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID pageId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordPublicContentPublished(
                companyId, brandId, actorUserId, pageId, " page ", " draft ");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("content.publication.published");
        assertThat(event.getResourceType()).isEqualTo("PAGE");
        assertThat(event.getResourceId()).isEqualTo(pageId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("fromStatus", "DRAFT")
                .containsEntry("toStatus", "PUBLISHED")
                .containsEntry("contentValuesIncluded", "false")
                .doesNotContainKeys(
                        "titleEn", "titleAr", "contentEn", "contentAr", "bodyEn", "bodyAr",
                        "questionEn", "questionAr", "answerEn", "answerAr", "imageFileId",
                        "targetUrl");
    }

    @Test
    void acceptsEverySkbPublicContentResourceType() {
        AuditService service = serviceWithoutContext();

        for (String resourceType : Set.of("PAGE", "CONTENT_BLOCK", "BANNER", "FAQ", "LEGAL_DOCUMENT")) {
            service.recordPublicContentPublished(
                    UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                    resourceType, "DRAFT");
        }

        verify(repository, org.mockito.Mockito.times(5)).save(any());
    }

    @Test
    void rejectsUnsupportedOrRepeatedPublicContentPublicationAudit() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID contentId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordPublicContentPublished(
                        companyId, null, actorUserId, contentId, "INTERNAL_NOTE", "DRAFT"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB public content type");
        assertThatThrownBy(() -> service.recordPublicContentPublished(
                        companyId, null, actorUserId, contentId, "PAGE", "PUBLISHED"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must transition to PUBLISHED");
        assertThatThrownBy(() -> service.recordPublicContentPublished(
                        companyId, null, actorUserId, contentId, "PAGE", "draft with private content"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("status code, not content");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsLegalDocumentChangeWithoutDocumentValues() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordLegalDocumentChanged(
                companyId, actorUserId, documentId, " privacy_policy ", "1.0", "1.1",
                Set.of("bodyAr", "bodyEn", "version"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("content.legal_document.changed");
        assertThat(event.getResourceType()).isEqualTo("LEGAL_DOCUMENT");
        assertThat(event.getResourceId()).isEqualTo(documentId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("legalDocumentType", "PRIVACY_POLICY")
                .containsEntry("previousVersion", "1.0")
                .containsEntry("newVersion", "1.1")
                .containsEntry("changedFields", "bodyAr,bodyEn,version")
                .containsEntry("documentValuesIncluded", "false")
                .doesNotContainKeys(
                        "titleEn", "titleAr", "bodyEn", "bodyAr", "previousBody", "newBody");
    }

    @Test
    void acceptsEverySkbLegalDocumentType() {
        AuditService service = serviceWithoutContext();

        for (String documentType : Set.of(
                "PRIVACY_POLICY", "TERMS_AND_CONDITIONS", "COOKIE_POLICY",
                "APPLICANT_PRIVACY_NOTICE", "CUSTOMER_PRIVACY_NOTICE", "EMPLOYEE_PRIVACY_NOTICE",
                "REFUND_POLICY", "DELIVERY_POLICY")) {
            service.recordLegalDocumentChanged(
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), documentType,
                    "1", "2", Set.of("version"));
        }

        verify(repository, org.mockito.Mockito.times(8)).save(any());
    }

    @Test
    void rejectsUnsafeLegalDocumentChangeAudit() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordLegalDocumentChanged(
                        companyId, actorUserId, documentId, "INTERNAL_CONTRACT", "1", "2",
                        Set.of("version")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB legal document type");
        assertThatThrownBy(() -> service.recordLegalDocumentChanged(
                        companyId, actorUserId, documentId, "PRIVACY_POLICY", "1", "2",
                        Set.of("bodyEn=private policy text")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB LegalDocument field names");
        assertThatThrownBy(() -> service.recordLegalDocumentChanged(
                        companyId, actorUserId, documentId, "PRIVACY_POLICY", "version with text", "2",
                        Set.of("version")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("version identifier, not content");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsSensitiveReadForCurrentUserContext() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordSensitiveRead("employee_sensitive_profile", resourceId);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("audit.sensitive.read");
        assertThat(event.getResourceType()).isEqualTo("employee_sensitive_profile");
        assertThat(event.getResourceId()).isEqualTo(resourceId);
    }

    @Test
    void recordsCustomerSensitiveDataReadWithoutContactValues() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordCustomerSensitiveDataRead(companyId, actorUserId, customerId);

        AuditEvent event = capturedEvent();
        assertThat(event.getAction()).isEqualTo("customer.sensitive_data.read");
        assertThat(event.getResourceType()).isEqualTo("CUSTOMER");
        assertThat(event.getResourceId()).isEqualTo(customerId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("permissionCode", "customer.sensitive.read")
                .containsEntry("sensitiveValuesIncluded", "false")
                .doesNotContainKeys("email", "phone", "address", "fullName");
    }

    @Test
    void recordsEmployeeSensitiveDataReadAtLegalEntityScopeWithoutSensitiveValues() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordEmployeeSensitiveDataRead(
                companyId, actorUserId, employeeId, RequiredScope.legalEntity(legalEntityId));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isNull();
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("hr.employee.sensitive_data.read");
        assertThat(event.getResourceType()).isEqualTo("EMPLOYEE");
        assertThat(event.getResourceId()).isEqualTo(employeeId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("permissionCode", "hr.employee.sensitive.read")
                .containsEntry("scopeType", "LEGAL_ENTITY")
                .containsEntry("scopeId", legalEntityId.toString())
                .containsEntry("sensitiveValuesIncluded", "false")
                .doesNotContainKeys(
                        "salary", "bankAccount", "nationalId", "iqama", "email", "phone",
                        "documentContent", "contractContent");
    }

    @Test
    void recordsEmployeeSensitiveDataReadAtBrandScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordEmployeeSensitiveDataRead(
                companyId, actorUserId, employeeId, RequiredScope.brand(brandId));

        AuditEvent event = capturedEvent();
        assertThat(event.getLegalEntityId()).isNull();
        assertThat(event.getBrandId()).isEqualTo(brandId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("scopeType", "BRAND")
                .containsEntry("scopeId", brandId.toString());
    }

    @Test
    void rejectsEmployeeSensitiveDataReadWithoutAnAllowedScope() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);

        assertThatThrownBy(() -> service.recordEmployeeSensitiveDataRead(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        RequiredScope.outlet(UUID.randomUUID())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("LEGAL_ENTITY or BRAND");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsEmployeeSensitiveDataUpdateWithFieldNamesOnly() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordEmployeeSensitiveDataUpdated(
                companyId,
                actorUserId,
                employeeId,
                RequiredScope.legalEntity(legalEntityId),
                Set.of("phone", "fullNameAr", "status"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isNull();
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("hr.employee.sensitive_data.updated");
        assertThat(event.getResourceType()).isEqualTo("EMPLOYEE");
        assertThat(event.getResourceId()).isEqualTo(employeeId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("permissionCode", "hr.employee.sensitive.update")
                .containsEntry("scopeType", "LEGAL_ENTITY")
                .containsEntry("scopeId", legalEntityId.toString())
                .containsEntry("changedFields", "fullNameAr,phone,status")
                .containsEntry("sensitiveValuesIncluded", "false")
                .doesNotContainKeys(
                        "previousValues", "newValues", "salary", "bankAccount", "nationalId",
                        "iqama", "documentContent", "contractContent");
    }

    @Test
    void recordsEmployeeSensitiveDataUpdateAtBrandScope() {
        UUID brandId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordEmployeeSensitiveDataUpdated(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                RequiredScope.brand(brandId), Set.of("hireDate"));

        AuditEvent event = capturedEvent();
        assertThat(event.getLegalEntityId()).isNull();
        assertThat(event.getBrandId()).isEqualTo(brandId);
    }

    @Test
    void rejectsUnsafeOrEmptyEmployeeSensitiveDataUpdateAudit() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordEmployeeSensitiveDataUpdated(
                        companyId, actorUserId, employeeId, RequiredScope.legalEntity(UUID.randomUUID()),
                        Set.of("phone=+966500000000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB Employee field names");
        assertThatThrownBy(() -> service.recordEmployeeSensitiveDataUpdated(
                        companyId, actorUserId, employeeId, RequiredScope.legalEntity(UUID.randomUUID()),
                        Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one");
        assertThatThrownBy(() -> service.recordEmployeeSensitiveDataUpdated(
                        companyId, actorUserId, employeeId, RequiredScope.outlet(UUID.randomUUID()),
                        Set.of("status")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("LEGAL_ENTITY or BRAND");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsExportForCurrentUserContext() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID exportId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordExport("crm_customer_export", exportId);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("audit.export");
        assertThat(event.getResourceType()).isEqualTo("crm_customer_export");
        assertThat(event.getResourceId()).isEqualTo(exportId);
    }

    @Test
    void recordsCompanyUpdateWithFieldNamesOnly() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordCompanyUpdated(
                companyId, actorUserId, Set.of("timezone", "nameAr", "defaultCurrency"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("organization.company.updated");
        assertThat(event.getResourceType()).isEqualTo("IKAL_COMPANY");
        assertThat(event.getResourceId()).isEqualTo(companyId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changedFields", "defaultCurrency,nameAr,timezone")
                .containsEntry("companyValuesIncluded", "false")
                .doesNotContainKeys(
                        "nameEn", "nameAr", "previousValues", "newValues", "timezone",
                        "defaultCurrency");
    }

    @Test
    void rejectsUnsafeOrEmptyCompanyUpdateAuditMetadata() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordCompanyUpdated(
                        companyId, actorUserId, Set.of("nameEn=Private Company Name")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mutable IkalCompany field names");
        assertThatThrownBy(() -> service.recordCompanyUpdated(
                        companyId, actorUserId, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsLegalEntityUpdateWithChangedFieldNamesAndNoValues() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordLegalEntityUpdated(
                companyId,
                legalEntityId,
                actorUserId,
                Set.of("status", "legalNameAr", "vatRegistrationNumber"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("legal_entity.updated");
        assertThat(event.getResourceType()).isEqualTo("LEGAL_ENTITY");
        assertThat(event.getResourceId()).isEqualTo(legalEntityId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changedFields", "legalNameAr,status,vatRegistrationNumber")
                .containsEntry("legalEntityValuesIncluded", "false")
                .doesNotContainKeys("legalNameAr", "vatRegistrationNumber", "statusReason");
    }

    @Test
    void rejectsUnsafeOrEmptyLegalEntityUpdateAuditMetadata() {
        AuditService service = serviceWithoutContext();
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordLegalEntityUpdated(
                        companyId,
                        legalEntityId,
                        actorUserId,
                        Set.of("vatRegistrationNumber=310000000000003")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unsupported LegalEntity field");
        assertThatThrownBy(() -> service.recordLegalEntityUpdated(
                        companyId, legalEntityId, actorUserId, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one changed LegalEntity field");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsBrandUpdateWithChangedFieldNamesAndNoValues() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordBrandUpdated(
                companyId,
                legalEntityId,
                brandId,
                actorUserId,
                Set.of("status", "nameAr", "legalEntityId", "descriptionEn"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("brand.updated");
        assertThat(event.getResourceType()).isEqualTo("BRAND");
        assertThat(event.getResourceId()).isEqualTo(brandId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changedFields", "descriptionEn,legalEntityId,nameAr,status")
                .containsEntry("brandValuesIncluded", "false")
                .doesNotContainKeys("nameAr", "descriptionEn", "legalEntityId", "statusReason");
    }

    @Test
    void rejectsUnsafeOrEmptyBrandUpdateAuditMetadata() {
        AuditService service = serviceWithoutContext();
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordBrandUpdated(
                        companyId,
                        null,
                        brandId,
                        actorUserId,
                        Set.of("descriptionEn=confidential launch plan")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unsupported Brand field");
        assertThatThrownBy(() -> service.recordBrandUpdated(
                        companyId, null, brandId, actorUserId, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one changed Brand field");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsMenuItemUpdateWithScopeAndChangedFieldNamesOnly() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordMenuItemUpdated(
                companyId, brandId, menuItemId, actorUserId,
                Set.of("descriptionAr", "productId", "displayNameEn", "caloriesKcal",
                        "productVariantId", "kitchenRoutingKey"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("menu.item.updated");
        assertThat(event.getResourceType()).isEqualTo("MENU_ITEM");
        assertThat(event.getResourceId()).isEqualTo(menuItemId);
        Map<String, String> details = OBJECT_MAPPER.readValue(
                event.getDetailsJson(), new TypeReference<>() {
                });
        assertThat(details)
                .containsEntry("changedFields",
                        "caloriesKcal,descriptionAr,displayNameEn,kitchenRoutingKey,productId,productVariantId")
                .containsEntry("menuItemValuesIncluded", "false")
                .doesNotContainKeys("caloriesKcal", "descriptionAr", "displayNameEn",
                        "kitchenRoutingKey", "productId", "productVariantId");
    }

    @Test
    void rejectsUnsafeOrEmptyMenuItemUpdateAuditMetadata() {
        AuditService service = serviceWithoutContext();
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordMenuItemUpdated(
                        companyId, brandId, itemId, actorId,
                        Set.of("descriptionEn=private menu content")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unsupported MenuItem field");
        assertThatThrownBy(() -> service.recordMenuItemUpdated(
                        companyId, brandId, itemId, actorId, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one changed MenuItem field");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsOutletUpdateWithScopeAndChangedFieldNamesOnly() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordOutletUpdated(
                companyId,
                legalEntityId,
                brandId,
                outletId,
                actorUserId,
                Set.of("status", "addressAr", "latitude", "legalEntityId"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("outlet.updated");
        assertThat(event.getResourceType()).isEqualTo("OUTLET");
        assertThat(event.getResourceId()).isEqualTo(outletId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changedFields", "addressAr,latitude,legalEntityId,status")
                .containsEntry("outletValuesIncluded", "false")
                .doesNotContainKeys("addressAr", "latitude", "legalEntityId", "statusReason");
    }

    @Test
    void rejectsUnsafeOrEmptyOutletUpdateAuditMetadata() {
        AuditService service = serviceWithoutContext();
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordOutletUpdated(
                        companyId,
                        null,
                        brandId,
                        outletId,
                        actorUserId,
                        Set.of("addressEn=private location")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unsupported Outlet field");
        assertThatThrownBy(() -> service.recordOutletUpdated(
                        companyId, null, brandId, outletId, actorUserId, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one changed Outlet field");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsKitchenUpdateWithChangedFieldNamesOnly() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordKitchenUpdated(
                companyId,
                kitchenId,
                actorUserId,
                Set.of("status", "nameAr", "capacityLevel", "kitchenType"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isNull();
        assertThat(event.getBrandId()).isNull();
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("kitchen.updated");
        assertThat(event.getResourceType()).isEqualTo("KITCHEN");
        assertThat(event.getResourceId()).isEqualTo(kitchenId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changedFields", "capacityLevel,kitchenType,nameAr,status")
                .containsEntry("kitchenValuesIncluded", "false")
                .doesNotContainKeys("nameAr", "capacityLevel", "statusReason");
    }

    @Test
    void rejectsUnsafeOrEmptyKitchenUpdateAuditMetadata() {
        AuditService service = serviceWithoutContext();
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordKitchenUpdated(
                        companyId,
                        kitchenId,
                        actorUserId,
                        Set.of("nameEn=confidential kitchen name")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unsupported Kitchen field");
        assertThatThrownBy(() -> service.recordKitchenUpdated(
                        companyId, kitchenId, actorUserId, Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one changed Kitchen field");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsBulkExportWithoutRowsFiltersOrFileLocation() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID exportId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordBulkExport(
                companyId, legalEntityId, brandId, actorUserId, exportId,
                " employee_records ", " csv ", 125);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("audit.bulk_export");
        assertThat(event.getResourceType()).isEqualTo("BULK_EXPORT");
        assertThat(event.getResourceId()).isEqualTo(exportId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("datasetCode", "EMPLOYEE_RECORDS")
                .containsEntry("format", "CSV")
                .containsEntry("recordCount", "125")
                .containsEntry("exportedDataIncluded", "false")
                .containsEntry("filterValuesIncluded", "false")
                .doesNotContainKeys(
                        "rows", "records", "filter", "query", "filename", "storageKey",
                        "downloadUrl", "signedUrl", "email", "phone", "nationalId");
    }

    @Test
    void acceptsSupportedBulkExportFormats() {
        AuditService service = serviceWithoutContext();

        for (String format : Set.of("CSV", "XLSX", "JSON", "PDF")) {
            service.recordBulkExport(
                    UUID.randomUUID(), null, null, UUID.randomUUID(), UUID.randomUUID(),
                    "ORDERS", format, 0);
        }

        verify(repository, org.mockito.Mockito.times(4)).save(any());
    }

    @Test
    void rejectsUnsafeBulkExportAuditMetadata() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID exportId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordBulkExport(
                        companyId, null, null, actorUserId, exportId,
                        "employees where email=user@example.com", "CSV", 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("code, not data");
        assertThatThrownBy(() -> service.recordBulkExport(
                        companyId, null, null, actorUserId, exportId,
                        "EMPLOYEES", "ZIP", 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("supported bulk export format");
        assertThatThrownBy(() -> service.recordBulkExport(
                        companyId, null, null, actorUserId, exportId,
                        "EMPLOYEES", "CSV", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be negative");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsIntegrationActionDetails() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordIntegrationAction("zatca", resourceId, "retry_submission");

        AuditEvent event = capturedEvent();
        assertThat(event.getAction()).isEqualTo("audit.integration.action");
        assertThat(event.getResourceType()).isEqualTo("zatca");
        assertThat(event.getResourceId()).isEqualTo(resourceId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("integrationName", "zatca")
                .containsEntry("integrationAction", "retry_submission");
    }

    @Test
    void recordsIntegrationActionWithFallbackDetailsWhenInputIsBlank() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordIntegrationAction(" ", null, " ");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("audit.integration.action");
        assertThat(event.getResourceType()).isEqualTo("integration");
        assertThat(event.getResourceId()).isNull();

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("integrationName", "integration")
                .containsEntry("integrationAction", "<none>");
    }

    @Test
    void recordsRoleChangeForCurrentUserContext() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        CurrentUser user = currentUser(actorUserId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordRoleChange(targetUserId, roleId, "user.role.assigned");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.role.changed");
        assertThat(event.getResourceType()).isEqualTo("ROLE");
        assertThat(event.getResourceId()).isEqualTo(roleId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changeType", "user.role.assigned")
                .containsEntry("roleId", roleId.toString())
                .containsEntry("targetUserId", targetUserId.toString());
    }

    @Test
    void recordsRoleAssignmentWithExplicitCompanyActorTargetAndRole() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordRoleAssigned(companyId, actorUserId, targetUserId, roleId);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.role.changed");
        assertThat(event.getResourceType()).isEqualTo("ROLE");
        assertThat(event.getResourceId()).isEqualTo(roleId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changeType", "user.role.assigned")
                .containsEntry("roleId", roleId.toString())
                .containsEntry("targetUserId", targetUserId.toString());
    }

    @Test
    void recordsUserDisableWithActorTargetAndReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordUserDisabled(companyId, actorUserId, targetUserId, "Employment ended");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.user.disabled");
        assertThat(event.getResourceType()).isEqualTo("USER");
        assertThat(event.getResourceId()).isEqualTo(targetUserId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("targetUserId", targetUserId.toString())
                .containsEntry("reason", "Employment ended");
    }

    @Test
    void recordsUserCreationWithActorTargetCompanyAndNonSensitiveDetails() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordUserCreated(
                companyId, actorUserId, targetUserId, UserType.INTERNAL, "INTERNAL_PROVISIONING");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.user.created");
        assertThat(event.getResourceType()).isEqualTo("USER");
        assertThat(event.getResourceId()).isEqualTo(targetUserId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("userType", "INTERNAL")
                .containsEntry("creationMethod", "INTERNAL_PROVISIONING")
                .doesNotContainKeys("email", "phone", "password", "providerSubject");
    }

    @Test
    void recordsUserUpdateWithFieldNamesButWithoutSensitiveValues() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordUserUpdated(
                companyId, actorUserId, targetUserId, Set.of("phone", "displayName", "mfaEnabled"));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.user.updated");
        assertThat(event.getResourceType()).isEqualTo("USER");
        assertThat(event.getResourceId()).isEqualTo(targetUserId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changedFields", "displayName,mfaEnabled,phone")
                .doesNotContainKeys("email", "phone", "displayName", "password", "providerSubject");
    }

    @Test
    void recordsScopeChangeForCurrentUserContext() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID accessScopeId = UUID.randomUUID();
        CurrentUser user = currentUser(actorUserId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordScopeChange(targetUserId, accessScopeId, "user.scope.assigned");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.scope.changed");
        assertThat(event.getResourceType()).isEqualTo("ACCESS_SCOPE");
        assertThat(event.getResourceId()).isEqualTo(accessScopeId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changeType", "user.scope.assigned")
                .containsEntry("accessScopeId", accessScopeId.toString())
                .containsEntry("targetUserId", targetUserId.toString());
    }

    @Test
    void recordsScopeAssignmentWithExplicitCompanyActorTargetAndScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID accessScopeId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordScopeAssigned(companyId, actorUserId, targetUserId, accessScopeId);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.scope.changed");
        assertThat(event.getResourceType()).isEqualTo("ACCESS_SCOPE");
        assertThat(event.getResourceId()).isEqualTo(accessScopeId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changeType", "user.scope.assigned")
                .containsEntry("accessScopeId", accessScopeId.toString())
                .containsEntry("targetUserId", targetUserId.toString());
    }

    @Test
    void recordsMenuPriceChangeWithBrandActorAmountsAndCurrency() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID menuItemPriceId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordMenuPriceChanged(
                companyId, brandId, actorUserId, menuItemPriceId, menuItemId,
                new BigDecimal("19.5"), new BigDecimal("21.0000"), "sar");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("menu.price.changed");
        assertThat(event.getResourceType()).isEqualTo("MENU_ITEM_PRICE");
        assertThat(event.getResourceId()).isEqualTo(menuItemPriceId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("menuItemId", menuItemId.toString())
                .containsEntry("previousPrice", "19.5000")
                .containsEntry("newPrice", "21.0000")
                .containsEntry("currency", "SAR");
    }

    @Test
    void recordsAvailabilityChangeWithoutUnavailabilityReasons() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID availabilityId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordMenuAvailabilityChanged(
                companyId, brandId, actorId, availabilityId, menuItemId, outletId,
                false, true, true);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorId);
        assertThat(event.getAction()).isEqualTo("menu.availability.changed");
        assertThat(event.getResourceType()).isEqualTo("BRANCH_AVAILABILITY");
        assertThat(event.getResourceId()).isEqualTo(availabilityId);
        Map<String, String> details = OBJECT_MAPPER.readValue(
                event.getDetailsJson(), new TypeReference<>() {
                });
        assertThat(details)
                .containsEntry("menuItemId", menuItemId.toString())
                .containsEntry("outletId", outletId.toString())
                .containsEntry("previousAvailable", "false")
                .containsEntry("newAvailable", "true")
                .containsEntry("unavailabilityReasonsChanged", "true")
                .containsEntry("unavailabilityReasonsIncluded", "false")
                .doesNotContainKeys("unavailableReasonEn", "unavailableReasonAr");
    }

    @Test
    void recordsInitialAvailabilityAsPreviouslyNotConfiguredAndRejectsNoOp() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID availabilityId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordMenuAvailabilityChanged(
                companyId, brandId, actorId, availabilityId, menuItemId, outletId,
                null, false, false);

        Map<String, String> details = OBJECT_MAPPER.readValue(
                capturedEvent().getDetailsJson(), new TypeReference<>() {
                });
        assertThat(details)
                .containsEntry("previousAvailable", "NOT_CONFIGURED")
                .containsEntry("newAvailable", "false");

        assertThatThrownBy(() -> service.recordMenuAvailabilityChanged(
                        companyId, brandId, actorId, availabilityId,
                        menuItemId, outletId, true, true, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("availability state or reasons must change");
    }

    @Test
    void rejectsUnchangedOrInvalidMenuPricesWithoutWritingAudit() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID priceId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordMenuPriceChanged(
                        companyId, brandId, actorUserId, priceId, itemId,
                        new BigDecimal("20.00"), new BigDecimal("20.0000"), "SAR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must actually change");
        assertThatThrownBy(() -> service.recordMenuPriceChanged(
                        companyId, brandId, actorUserId, priceId, itemId,
                        new BigDecimal("20.00"), new BigDecimal("-1.00"), "SAR"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.recordMenuPriceChanged(
                        companyId, brandId, actorUserId, priceId, itemId,
                        new BigDecimal("20.00"), new BigDecimal("21.00"), "NOT_A_CURRENCY"))
                .isInstanceOf(IllegalArgumentException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void rejectsPriceAuditValuesOutsideNumeric19ScaleAndRequiredIdentifiers() {
        AuditService service = serviceWithoutContext();
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID priceId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordMenuPriceChanged(
                        companyId, brandId, actorId, priceId, itemId,
                        new BigDecimal("20.0000"), new BigDecimal("20.00001"), "SAR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 4 decimal places");
        assertThatThrownBy(() -> service.recordMenuPriceChanged(
                        companyId, brandId, actorId, priceId, itemId,
                        new BigDecimal("20.0000"),
                        new BigDecimal("1000000000000000.0000"), "SAR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("numeric(19, 4)");
        assertThatThrownBy(() -> service.recordMenuPriceChanged(
                        companyId, brandId, null, priceId, itemId,
                        new BigDecimal("20.0000"), new BigDecimal("21.0000"), "SAR"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("actorUserId is required");
        assertThatThrownBy(() -> service.recordMenuPriceChanged(
                        companyId, brandId, actorId, priceId, null,
                        new BigDecimal("20.0000"), new BigDecimal("21.0000"), "SAR"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("menuItemId is required");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsOrderCancellationWithScopeActorTransitionAndReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordOrderCancelled(
                companyId, legalEntityId, brandId, actorUserId, orderId,
                " accepted ", " Customer requested cancellation ");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("order.cancelled");
        assertThat(event.getResourceType()).isEqualTo("ORDER");
        assertThat(event.getResourceId()).isEqualTo(orderId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .hasSize(3)
                .containsEntry("fromStatus", "ACCEPTED")
                .containsEntry("toStatus", "CANCELLED")
                .containsEntry("reason", "Customer requested cancellation");
    }

    @Test
    void redactsAuthenticationSecretsFromOrderCancellationReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordOrderCancelled(companyId, null, brandId, actorUserId, orderId,
                "PLACED", "Customer request Authorization: Bearer secret-token");

        Map<String, String> details = OBJECT_MAPPER.readValue(
                capturedEvent().getDetailsJson(), new TypeReference<>() { });
        assertThat(details)
                .hasSize(3)
                .containsEntry("fromStatus", "PLACED")
                .containsEntry("toStatus", "CANCELLED")
                .containsEntry("reason",
                        "Customer request Authorization: Bearer [REDACTED]");
        assertThat(details.toString()).doesNotContain("secret-token");
    }

    @Test
    void rejectsInvalidOrRepeatedOrderCancellationAudit() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordOrderCancelled(
                        companyId, null, brandId, actorUserId, orderId, "CANCELLED", "Repeated"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must transition");
        assertThatThrownBy(() -> service.recordOrderCancelled(
                        companyId, null, brandId, actorUserId, orderId, "PLACED", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reason is required");
        assertThatThrownBy(() -> service.recordOrderCancelled(
                        companyId, null, brandId, actorUserId, orderId, " ", "Customer request"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("previousStatus is required");
        assertThatThrownBy(() -> service.recordOrderCancelled(
                        companyId, null, brandId, actorUserId, orderId, "UNKNOWN", "Customer request"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB order status");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsRefundActionWithScopeActorOrderPaymentAndMoney() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordRefundAction(
                companyId, legalEntityId, brandId, actorUserId, orderId, paymentId,
                " requested ", new BigDecimal("25.5"), "sar", "Duplicate order");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("payment.refund.requested");
        assertThat(event.getResourceType()).isEqualTo("PAYMENT");
        assertThat(event.getResourceId()).isEqualTo(paymentId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("refundAction", "REQUESTED")
                .containsEntry("orderId", orderId.toString())
                .containsEntry("amount", "25.5000")
                .containsEntry("currency", "SAR")
                .containsEntry("reason", "Duplicate order");
    }

    @Test
    void rejectsUnsupportedOrInvalidRefundActionsWithoutWritingAudit() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordRefundAction(
                        companyId, null, brandId, actorUserId, orderId, paymentId,
                        "BYPASSED", new BigDecimal("10.00"), "SAR", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not supported");
        assertThatThrownBy(() -> service.recordRefundAction(
                        companyId, null, brandId, actorUserId, orderId, paymentId,
                        "APPROVED", BigDecimal.ZERO, "SAR", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than zero");
        assertThatThrownBy(() -> service.recordRefundAction(
                        companyId, null, brandId, actorUserId, orderId, paymentId,
                        "APPROVED", new BigDecimal("10.00"), "INVALID", null))
                .isInstanceOf(IllegalArgumentException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void recordsProviderRefundLifecycleActionsAndRedactsSensitiveReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordRefundAction(companyId, null, brandId, actorUserId, orderId,
                paymentId, "SUBMITTED_TO_PROVIDER", new BigDecimal("10.0000"), "SAR",
                "provider submission paymentToken=tok_private cvv=123");

        AuditEvent event = capturedEvent();
        Map<String, String> details = OBJECT_MAPPER.readValue(
                event.getDetailsJson(), new TypeReference<>() { });
        assertThat(event.getAction()).isEqualTo("payment.refund.submitted_to_provider");
        assertThat(details)
                .containsEntry("refundAction", "SUBMITTED_TO_PROVIDER")
                .containsEntry("orderId", orderId.toString())
                .containsEntry("amount", "10.0000")
                .containsEntry("currency", "SAR");
        assertThat(details.get("reason"))
                .contains("paymentToken=[REDACTED]", "cvv=[REDACTED]")
                .doesNotContain("tok_private", "123");
    }

    @Test
    void recordsWebhookPaymentStatusChangeWithoutHumanActor() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordPaymentStatusChanged(
                companyId, legalEntityId, brandId, null, orderId, paymentId,
                " authorized ", "captured", "webhook", "Provider verified capture");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isNull();
        assertThat(event.getAction()).isEqualTo("payment.status.changed");
        assertThat(event.getResourceType()).isEqualTo("PAYMENT");
        assertThat(event.getResourceId()).isEqualTo(paymentId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("orderId", orderId.toString())
                .containsEntry("fromStatus", "AUTHORIZED")
                .containsEntry("toStatus", "CAPTURED")
                .containsEntry("transitionSource", "WEBHOOK")
                .containsEntry("reason", "Provider verified capture");
    }

    @Test
    void rejectsInvalidOrNoOpPaymentStatusAudits() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordPaymentStatusChanged(
                        companyId, null, brandId, actorUserId, orderId, paymentId,
                        "AUTHORIZED", "AUTHORIZED", "API", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must actually change");
        assertThatThrownBy(() -> service.recordPaymentStatusChanged(
                        companyId, null, brandId, actorUserId, orderId, paymentId,
                        "UNKNOWN", "CAPTURED", "API", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB payment status");
        assertThatThrownBy(() -> service.recordPaymentStatusChanged(
                        companyId, null, brandId, null, orderId, paymentId,
                        "INITIATED", "AUTHORIZED", "API", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("actorUserId is required");
        assertThatThrownBy(() -> service.recordPaymentStatusChanged(
                        companyId, null, brandId, null, orderId, paymentId,
                        "INITIATED", "AUTHORIZED", "UNVERIFIED_CALLBACK", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("transitionSource is not supported");
        assertThatThrownBy(() -> service.recordPaymentStatusChanged(
                        companyId, null, brandId, actorUserId, orderId, paymentId,
                        "INITIATED", "CAPTURED", "PROVIDER_VERIFICATION", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("transition is not supported");
        assertThatThrownBy(() -> service.recordPaymentStatusChanged(
                        companyId, null, brandId, actorUserId, orderId, paymentId,
                        "AUTHORIZED", "CAPTURED", "WEBHOOK", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("actorUserId must be absent");

        verify(repository, never()).save(any());
    }

    @Test
    void paymentStatusAuditRedactsPaymentSecretsFromReason() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        serviceWithoutContext().recordPaymentStatusChanged(
                companyId, null, brandId, actorUserId, orderId, paymentId,
                "INITIATED", "AUTHORIZED", "PROVIDER_VERIFICATION",
                "provider response cardNumber=4111111111111111 cvv=123");

        AuditEvent event = capturedEvent();
        Map<String, String> details = OBJECT_MAPPER.readValue(
                event.getDetailsJson(), new TypeReference<>() { });
        assertThat(details)
                .containsEntry("orderId", orderId.toString())
                .containsEntry("fromStatus", "INITIATED")
                .containsEntry("toStatus", "AUTHORIZED")
                .containsEntry("transitionSource", "PROVIDER_VERIFICATION");
        assertThat(details.get("reason"))
                .contains("cardNumber=[REDACTED]", "cvv=[REDACTED]")
                .doesNotContain("4111111111111111", "123");
    }

    @Test
    void recordsComplaintReplyWithoutPersistingReplyContent() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID complaintId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordComplaintReplied(
                companyId, brandId, actorUserId, complaintId,
                "in_review", "waiting_customer", true);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("complaint.replied");
        assertThat(event.getResourceType()).isEqualTo("COMPLAINT");
        assertThat(event.getResourceId()).isEqualTo(complaintId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("fromStatus", "IN_REVIEW")
                .containsEntry("toStatus", "WAITING_CUSTOMER")
                .containsEntry("customerVisible", "true")
                .containsEntry("replyContentIncluded", "false")
                .doesNotContainKeys("reply", "replyBody", "body", "content");
    }

    @Test
    void recordsComplaintClosureWithControlledTerminalStatus() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID complaintId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordComplaintClosed(
                companyId, brandId, actorUserId, complaintId,
                "waiting_customer", "resolved", "Issue resolved with customer");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("complaint.closed");
        assertThat(event.getResourceType()).isEqualTo("COMPLAINT");
        assertThat(event.getResourceId()).isEqualTo(complaintId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("fromStatus", "WAITING_CUSTOMER")
                .containsEntry("toStatus", "RESOLVED")
                .containsEntry("reason", "Issue resolved with customer");
    }

    @Test
    void recordsFinalClosedComplaintStatus() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID complaintId = UUID.randomUUID();

        serviceWithoutContext().recordComplaintClosed(
                companyId, brandId, actorUserId, complaintId,
                "RESOLVED", "CLOSED", "Final closure");

        AuditEvent event = capturedEvent();
        Map<String, String> details = OBJECT_MAPPER.readValue(
                event.getDetailsJson(), new TypeReference<>() { });
        assertThat(event.getAction()).isEqualTo("complaint.closed");
        assertThat(details)
                .containsEntry("fromStatus", "RESOLVED")
                .containsEntry("toStatus", "CLOSED")
                .containsEntry("reason", "Final closure");
    }

    @Test
    void rejectsComplaintClosureAuditWithoutARealTransitionOrReason() {
        AuditService service = serviceWithoutContext();
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID complaintId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordComplaintClosed(
                        companyId, brandId, actorUserId, complaintId,
                        "RESOLVED", "RESOLVED", "Repeated closure"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must actually change");
        assertThatThrownBy(() -> service.recordComplaintClosed(
                        companyId, brandId, actorUserId, complaintId,
                        "RESOLVED", "CLOSED", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("complaint closure reason is required");

        verify(repository, never()).save(any());
    }

    @Test
    void rejectsRepliesToClosedComplaintsAndInvalidClosureTransitions() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID complaintId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordComplaintReplied(
                        companyId, brandId, actorUserId, complaintId,
                        "RESOLVED", "RESOLVED", true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-terminal");
        assertThatThrownBy(() -> service.recordComplaintClosed(
                        companyId, brandId, actorUserId, complaintId,
                        "OPEN", "IN_REVIEW", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("RESOLVED or REJECTED");
        assertThatThrownBy(() -> service.recordComplaintClosed(
                        companyId, brandId, actorUserId, complaintId,
                        "UNKNOWN", "RESOLVED", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB complaint status");

        verify(repository, never()).save(any());
    }

    @Test
    void recordsJobApplicationStatusChangeWithoutApplicantSensitiveData() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        UUID jobPostId = UUID.randomUUID();
        AuditService service = serviceWithoutContext();

        service.recordJobApplicationStatusChanged(
                companyId, actorUserId, applicationId, jobPostId,
                " under_review ", "shortlisted");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("recruitment.application.status.changed");
        assertThat(event.getResourceType()).isEqualTo("JOB_APPLICATION");
        assertThat(event.getResourceId()).isEqualTo(applicationId);
        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("jobPostId", jobPostId.toString())
                .containsEntry("fromStatus", "UNDER_REVIEW")
                .containsEntry("toStatus", "SHORTLISTED")
                .containsEntry("sensitiveApplicantDataIncluded", "false")
                .doesNotContainKeys(
                        "applicantName", "applicantEmail", "applicantPhone", "cvFileId",
                        "cvContent", "coverLetter", "interviewNotes", "rejectionReason");
    }

    @Test
    void rejectsInvalidOrNoOpJobApplicationStatusAudit() {
        AuditService service = new AuditService(repository, contextProvider, permissionDeniedRiskService);
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        UUID jobPostId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordJobApplicationStatusChanged(
                        companyId, actorUserId, applicationId, jobPostId,
                        "SUBMITTED", "SUBMITTED"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must actually change");
        assertThatThrownBy(() -> service.recordJobApplicationStatusChanged(
                        companyId, actorUserId, applicationId, jobPostId,
                        "SUBMITTED", "UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKB job application status");

        verify(repository, never()).save(any());
    }

    private AuditService serviceWithContext(RequestContext context) {
        when(contextProvider.current()).thenReturn(Optional.of(context));
        return new AuditService(repository, contextProvider, permissionDeniedRiskService);
    }

    private AuditService serviceWithoutContext() {
        org.mockito.Mockito.lenient()
                .when(contextProvider.current())
                .thenReturn(Optional.empty());
        return new AuditService(repository, contextProvider, permissionDeniedRiskService);
    }

    private AuditEvent capturedEvent() {
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    private static CurrentUser currentUser(UUID userId, UUID companyId) {
        return new CurrentUser(
                userId,
                companyId,
                "oidc-subject",
                Set.of("orders.order.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, UUID.randomUUID())));
    }
}
