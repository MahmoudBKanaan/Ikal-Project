package com.ikal.ops.zatca.service;

import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.repository.CustomerInvoiceLineRepository;
import com.ikal.ops.accounting.repository.CustomerInvoiceRepository;
import com.ikal.ops.accounting.repository.InvoiceTaxSubtotalRepository;
import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.repository.UserRoleRepository;
import com.ikal.ops.zatca.domain.ZatcaProfile;
import com.ikal.ops.zatca.domain.ZatcaSubmission;
import com.ikal.ops.zatca.dto.ZatcaProfileResponse;
import com.ikal.ops.zatca.dto.ZatcaSubmissionResponse;
import com.ikal.ops.zatca.dto.ZatcaProfileUpdateRequest;
import com.ikal.ops.zatca.repository.ZatcaProfileRepository;
import com.ikal.ops.zatca.repository.ZatcaSubmissionRepository;
import com.ikal.ops.zatca.signing.SimulatorInvoiceSigner;
import com.ikal.ops.zatca.xml.UblInvoiceDocument;
import com.ikal.ops.zatca.xml.UblInvoiceValidator;
import com.ikal.ops.zatca.xml.UblInvoiceWriter;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

@Service
public class ZatcaSimulatorService {
    private final ZatcaProfileRepository profiles;
    private final ZatcaSubmissionRepository submissions;
    private final CustomerInvoiceRepository invoices;
    private final CustomerInvoiceLineRepository lines;
    private final InvoiceTaxSubtotalRepository taxGroups;
    private final BrandRepository brands;
    private final OutletRepository outlets;
    private final PermissionService permissions;
    private final AuditService audit;
    private final UserRoleRepository userRoles;
    private final Clock clock = Clock.systemUTC();

    public ZatcaSimulatorService(
            ZatcaProfileRepository profiles,
            ZatcaSubmissionRepository submissions,
            CustomerInvoiceRepository invoices,
            CustomerInvoiceLineRepository lines,
            InvoiceTaxSubtotalRepository taxGroups,
            BrandRepository brands,
            OutletRepository outlets,
            PermissionService permissions,
            AuditService audit,
            UserRoleRepository userRoles) {
        this.profiles = profiles;
        this.submissions = submissions;
        this.invoices = invoices;
        this.lines = lines;
        this.taxGroups = taxGroups;
        this.brands = brands;
        this.outlets = outlets;
        this.permissions = permissions;
        this.audit = audit;
        this.userRoles = userRoles;
    }

    @Transactional(readOnly = true)
    public List<ZatcaProfileResponse> listProfiles(UUID legalEntityId, CurrentUser user) {
        permissions.require(user, "zatca.manage", RequiredScope.legalEntity(legalEntityId));
        return profiles.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByUpdatedAtDesc(user.ikalCompanyId())
                .stream().filter(value -> value.getLegalEntityId().equals(legalEntityId))
                .map(this::toProfile).toList();
    }

    @Transactional
    public ZatcaProfileResponse updateProfile(UUID id, ZatcaProfileUpdateRequest request,
            CurrentUser user) {
        ZatcaProfile profile = profiles.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("zatcaProfile"));
        permissions.require(user, "zatca.manage", RequiredScope.legalEntity(profile.getLegalEntityId()));
        String configuration = "{\"clearanceEnabled\":" + request.clearanceEnabled()
                + ",\"reportingEnabled\":" + request.reportingEnabled() + "}";
        profile.update(request.environment().trim().toUpperCase(Locale.ROOT), configuration,
                request.status().trim().toUpperCase(Locale.ROOT), request.simulation(), false);
        profile.markUpdated(user.userId());
        return toProfile(profiles.save(profile));
    }

    @Transactional
    public ZatcaSubmissionResponse validate(UUID invoiceId, CurrentUser user) {
        CustomerInvoice invoice = requireInvoice(invoiceId, user);
        permissions.require(user, "zatca.manage", RequiredScope.legalEntity(invoice.getLegalEntityId()));
        var document = UblInvoiceDocument.build(
                invoice,
                lines.findAllByInvoiceIdAndDeletedAtIsNullOrderByLineNumberAsc(invoice.getId()),
                taxGroups.findAllByInvoiceIdAndDeletedAtIsNullOrderByVatCategoryAsc(invoice.getId()),
                brands.findAccessibleById(invoice.getBrandId()).orElse(null),
                invoice.getOutletId() == null ? null : outlets.findAccessibleById(invoice.getOutletId()).orElse(null),
                null);
        var result = UblInvoiceValidator.validate(document);
        audit.record(AuditCommand.of(invoice.getIkalCompanyId(), invoice.getLegalEntityId(),
                invoice.getBrandId(), user.userId(), "zatca-invoice.validated",
                "CUSTOMER_INVOICE", invoice.getId()));
        return new ZatcaSubmissionResponse(null, invoice.getId(),
                result.valid() ? "VALIDATED" : "REJECTED",
                result.valid() ? "accepted" : "rejected",
                null, invoice.getXmlSha256(), 0, null, result.violations());
    }

    @Transactional
    public ZatcaSubmissionResponse submit(UUID invoiceId, CurrentUser user) {
        CustomerInvoice invoice = requireInvoice(invoiceId, user);
        permissions.require(user, "zatca.manage", RequiredScope.legalEntity(invoice.getLegalEntityId()));
        List<ZatcaSubmission> existing = submissions
                .findAllByInvoiceIdAndDeletedAtIsNullOrderByCreatedAtDesc(invoiceId);
        if (!existing.isEmpty()) return toSubmission(existing.getFirst(), List.of());
        ZatcaProfile profile = profiles.findByLegalEntityIdAndDeletedAtIsNull(invoice.getLegalEntityId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("zatcaProfile"));
        byte[] xml = UblInvoiceWriter.write(UblInvoiceDocument.build(
                invoice,
                lines.findAllByInvoiceIdAndDeletedAtIsNullOrderByLineNumberAsc(invoice.getId()),
                taxGroups.findAllByInvoiceIdAndDeletedAtIsNullOrderByVatCategoryAsc(invoice.getId()),
                brands.findAccessibleById(invoice.getBrandId()).orElse(null),
                invoice.getOutletId() == null ? null : outlets.findAccessibleById(invoice.getOutletId()).orElse(null),
                null));
        var validation = UblInvoiceValidator.validate(UblInvoiceDocument.build(
                invoice,
                lines.findAllByInvoiceIdAndDeletedAtIsNullOrderByLineNumberAsc(invoice.getId()),
                taxGroups.findAllByInvoiceIdAndDeletedAtIsNullOrderByVatCategoryAsc(invoice.getId()),
                brands.findAccessibleById(invoice.getBrandId()).orElse(null),
                invoice.getOutletId() == null ? null : outlets.findAccessibleById(invoice.getOutletId()).orElse(null),
                null));
        if (!validation.valid()) {
            throw new IllegalStateException("invoice must pass structural validation before submission");
        }
        ZatcaSubmission submission = new ZatcaSubmission(
                invoice.getIkalCompanyId(), invoice.getId(), profile.getId(),
                SimulatorInvoiceSigner.sha256Hex(xml));
        submission.assignRequestMetadata("{\"simulator\":true}");
        submission.markCreated(user.userId());
        submissions.save(submission);
        audit.record(AuditCommand.of(invoice.getIkalCompanyId(), invoice.getLegalEntityId(),
                invoice.getBrandId(), user.userId(), "zatca-submission.requested",
                "ZATCA_SUBMISSION", submission.getId()));
        return toSubmission(submission, List.of());
    }

    @Transactional(readOnly = true)
    public ZatcaSubmissionResponse getSubmission(UUID id, CurrentUser user) {
        ZatcaSubmission submission = submissions.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("zatcaSubmission"));
        CustomerInvoice invoice = invoices.findByIdAndDeletedAtIsNull(submission.getInvoiceId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("invoice"));
        permissions.require(user, "zatca.manage", RequiredScope.legalEntity(invoice.getLegalEntityId()));
        return toSubmission(submission, List.of());
    }

    @Transactional
    public ZatcaSubmissionResponse applySimulatorResult(UUID submissionId, String outcome, CurrentUser user) {
        requireDevAdmin(user);
        ZatcaSubmission submission = submissions.findByIdAndDeletedAtIsNull(submissionId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("zatcaSubmission"));
        CustomerInvoice invoice = invoices.findByIdAndDeletedAtIsNull(submission.getInvoiceId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("invoice"));
        permissions.require(user, "zatca.manage", RequiredScope.legalEntity(invoice.getLegalEntityId()));
        String normalized = outcome.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "accepted" -> submission.applyOutcome("ACCEPTED", "accepted",
                    "SIM-" + invoice.getInvoiceNumber(), "{\"simulator\":\"accepted\"}");
            case "accepted_with_warnings", "accepted with warnings" -> submission.applyOutcome(
                    "ACCEPTED_WITH_WARNINGS", "accepted_with_warnings",
                    "SIM-" + invoice.getInvoiceNumber(), "{\"simulator\":\"accepted_with_warnings\"}");
            case "rejected" -> submission.applyOutcome("REJECTED", "rejected", null,
                    "{\"simulator\":\"rejected\"}");
            case "timeout" -> submission.applyOutcome("TIMEOUT", "timeout", null,
                    "{\"simulator\":\"timeout\"}");
            case "delay", "delayed" -> submission.markRetryable(
                    clock.instant().plus(Duration.ofMinutes(5)), "{\"simulator\":\"delayed\"}");
            case "duplicate", "duplicate submission" -> submission.applyOutcome(
                    "DUPLICATE", "duplicate", "SIM-" + invoice.getInvoiceNumber(),
                    "{\"simulator\":\"duplicate\"}");
            default -> throw new IllegalArgumentException("unsupported ZATCA simulator outcome");
        }
        submission.markUpdated(user.userId());
        submissions.save(submission);
        audit.record(AuditCommand.of(invoice.getIkalCompanyId(), invoice.getLegalEntityId(),
                invoice.getBrandId(), user.userId(),
                "zatca-submission." + (submission.getOutcome() == null ? "requested" : submission.getOutcome()),
                "ZATCA_SUBMISSION", submission.getId()));
        return toSubmission(submission, List.of());
    }

    @Transactional
    public ZatcaSubmissionResponse retry(UUID submissionId, CurrentUser user) {
        ZatcaSubmission submission = submissions.findByIdAndDeletedAtIsNull(submissionId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("zatcaSubmission"));
        CustomerInvoice invoice = invoices.findByIdAndDeletedAtIsNull(submission.getInvoiceId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("invoice"));
        permissions.require(user, "zatca.manage", RequiredScope.legalEntity(invoice.getLegalEntityId()));
        submission.retry();
        submission.markUpdated(user.userId());
        submissions.save(submission);
        audit.record(AuditCommand.of(invoice.getIkalCompanyId(), invoice.getLegalEntityId(),
                invoice.getBrandId(), user.userId(), "zatca-submission.retried",
                "ZATCA_SUBMISSION", submission.getId()));
        return toSubmission(submission, List.of());
    }

    @Transactional(readOnly = true)
    public List<CustomerInvoice> listInvoices(UUID legalEntityId, CurrentUser user) {
        permissions.require(user, "vat.read", RequiredScope.legalEntity(legalEntityId));
        return invoices.search(user.ikalCompanyId(), legalEntityId);
    }

    @Transactional(readOnly = true)
    public CustomerInvoice requireInvoice(UUID invoiceId, CurrentUser user) {
        CustomerInvoice invoice = invoices.findByIdAndDeletedAtIsNull(invoiceId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("invoice"));
        if (!invoice.belongsToIkalCompany(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("invoice");
        }
        if (user.hasPermission("zatca.manage"))
            permissions.require(user, "zatca.manage", RequiredScope.legalEntity(invoice.getLegalEntityId()));
        else permissions.require(user, "vat.read", RequiredScope.legalEntity(invoice.getLegalEntityId()));
        return invoice;
    }

    private ZatcaProfileResponse toProfile(ZatcaProfile profile) {
        String config = Objects.toString(profile.getConfigurationJson(), "");
        return new ZatcaProfileResponse(profile.getId(), profile.getLegalEntityId(),
                profile.getEnvironment(), profile.getStatus(),
                profile.isSimulation(), profile.isProductionApproved(),
                config.contains("\"clearanceEnabled\":true"),
                config.contains("\"reportingEnabled\":true"),
                "DEVELOPMENT SIMULATION ONLY — NOT PRODUCTION-CERTIFIED");
    }

    private ZatcaSubmissionResponse toSubmission(ZatcaSubmission submission, List<String> violations) {
        return new ZatcaSubmissionResponse(submission.getId(), submission.getInvoiceId(),
                submission.getStatus(), submission.getOutcome(), submission.getExternalReference(),
                submission.getPayloadSha256(), submission.getAttemptCount(), submission.getNextRetryAt(),
                violations);
    }

    private void requireDevAdmin(CurrentUser user) {
        if (!userRoles.hasActiveDevSuperAdminRole(user.userId(), user.ikalCompanyId())) {
            throw new AccessDeniedException("DEV_SUPER_ADMIN role is required");
        }
    }
}
