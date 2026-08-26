package com.ikal.ops.vat.service;

import com.ikal.ops.accounting.domain.CustomerInvoice;
import com.ikal.ops.accounting.repository.CustomerInvoiceRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.vat.domain.TaxCode;
import com.ikal.ops.vat.domain.VatReport;
import com.ikal.ops.vat.dto.TaxCodeResponse;
import com.ikal.ops.vat.dto.TaxCodeWriteRequest;
import com.ikal.ops.vat.dto.VatReportResponse;
import com.ikal.ops.vat.repository.TaxCodeRepository;
import com.ikal.ops.vat.repository.VatReportRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

@Service
public class VatManagementService {
    private final TaxCodeRepository taxCodes;
    private final VatReportRepository reports;
    private final CustomerInvoiceRepository invoices;
    private final LegalEntityRepository legalEntities;
    private final PermissionService permissions;
    private final JdbcTemplate jdbc;
    private final Clock clock = Clock.systemUTC();

    public VatManagementService(
            TaxCodeRepository taxCodes,
            VatReportRepository reports,
            CustomerInvoiceRepository invoices,
            LegalEntityRepository legalEntities,
            PermissionService permissions,
            JdbcTemplate jdbc) {
        this.taxCodes = taxCodes;
        this.reports = reports;
        this.invoices = invoices;
        this.legalEntities = legalEntities;
        this.permissions = permissions;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<TaxCodeResponse> listCodes(UUID legalEntityId, CurrentUser user) {
        requireVatRead(user, legalEntityId);
        return taxCodes.findAllByLegalEntityIdAndDeletedAtIsNullOrderByCodeAsc(legalEntityId)
                .stream().map(this::toCode).toList();
    }

    @Transactional
    public TaxCodeResponse createCode(TaxCodeWriteRequest request, CurrentUser user) {
        requireVatManage(user, request.legalEntityId());
        requireLegalEntity(request.legalEntityId(), user);
        if (taxCodes.existsByLegalEntityIdAndCodeAndDeletedAtIsNull(
                request.legalEntityId(), request.code().trim().toUpperCase(java.util.Locale.ROOT)))
            throw new IllegalStateException("tax code already exists for legal entity");
        TaxCode code = new TaxCode(user.ikalCompanyId(), request.legalEntityId(), request.code(),
                request.rate(), request.taxType(), request.category(), request.validFrom(),
                request.validTo(), request.status());
        code.markCreated(user.userId());
        return toCode(taxCodes.save(code));
    }

    @Transactional
    public TaxCodeResponse updateCode(UUID id, TaxCodeWriteRequest request, CurrentUser user) {
        requireVatManage(user, request.legalEntityId());
        TaxCode code = taxCodes.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("taxCode"));
        if (!code.getLegalEntityId().equals(request.legalEntityId()))
            throw new IllegalArgumentException("legalEntityId is immutable");
        code.update(request.rate(), request.taxType(), request.category(), request.validFrom(),
                request.validTo(), request.status());
        code.markUpdated(user.userId());
        return toCode(taxCodes.save(code));
    }

    @Transactional(readOnly = true)
    public List<VatReportResponse> listReports(UUID legalEntityId, CurrentUser user) {
        requireVatRead(user, legalEntityId);
        return reports.findAllByLegalEntityIdAndDeletedAtIsNullOrderByPeriodStartDesc(legalEntityId)
                .stream().map(this::toReport).toList();
    }

    @Transactional
    public VatReportResponse generate(UUID legalEntityId, LocalDate start, LocalDate end, CurrentUser user) {
        requireVatManage(user, legalEntityId);
        requireLegalEntity(legalEntityId, user);
        VatReport report = new VatReport(user.ikalCompanyId(), legalEntityId, start, end);
        report.markCreated(user.userId());
        BigDecimal output = invoices.search(user.ikalCompanyId(), legalEntityId).stream()
                .filter(invoice -> !invoice.getIssuedAt().isBefore(start.atStartOfDay().toInstant(java.time.ZoneOffset.UTC)))
                .filter(invoice -> invoice.getIssuedAt().isBefore(end.plusDays(1).atStartOfDay().toInstant(java.time.ZoneOffset.UTC)))
                .map(CustomerInvoice::getTaxTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal input = jdbc.queryForObject("""
                SELECT COALESCE(SUM(ROUND(ROUND(grl.quantity * pol.unit_price,2)
                    * pol.tax_rate / 100,2)),0)::numeric(19,4)
                  FROM goods_receipts gr
                  JOIN purchase_orders po ON po.id=gr.purchase_order_id
                  JOIN goods_receipt_lines grl ON grl.goods_receipt_id=gr.id AND grl.deleted_at IS NULL
                  JOIN purchase_order_lines pol ON pol.id=grl.purchase_order_line_id AND pol.deleted_at IS NULL
                 WHERE gr.ikal_company_id=? AND po.legal_entity_id=? AND gr.status='POSTED'
                   AND gr.deleted_at IS NULL AND gr.received_at>=? AND gr.received_at<?
                """, BigDecimal.class, user.ikalCompanyId(), legalEntityId,
                start.atStartOfDay(java.time.ZoneOffset.UTC).toInstant(),
                end.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant());
        report.applyTotals(output.setScale(4), Objects.requireNonNull(input).setScale(4), clock.instant());
        return toReport(reports.save(report));
    }

    @Transactional(readOnly = true)
    public VatReportResponse get(UUID id, CurrentUser user) {
        VatReport report = reports.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("vatReport"));
        requireVatRead(user, report.getLegalEntityId());
        return toReport(report);
    }

    @Transactional
    public VatReportResponse finalize(UUID id, CurrentUser user) {
        VatReport report = reports.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("vatReport"));
        requireVatManage(user, report.getLegalEntityId());
        report.finalizeReport(clock.instant());
        report.markUpdated(user.userId());
        return toReport(reports.save(report));
    }

    private void requireLegalEntity(UUID legalEntityId, CurrentUser user) {
        legalEntities.findAccessibleById(legalEntityId)
                .filter(entity -> entity.belongsToIkalCompany(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("legalEntity"));
    }

    private void requireVatRead(CurrentUser user, UUID legalEntityId) {
        permissions.require(user, "vat.read", RequiredScope.legalEntity(legalEntityId));
    }

    private void requireVatManage(CurrentUser user, UUID legalEntityId) {
        permissions.require(user, "vat.manage", RequiredScope.legalEntity(legalEntityId));
    }

    private TaxCodeResponse toCode(TaxCode code) {
        return new TaxCodeResponse(code.getId(), code.getLegalEntityId(), code.getCode(),
                code.getRate(), code.getTaxType(), code.getCategory(), code.getValidFrom(),
                code.getValidTo(), code.getStatus());
    }

    private VatReportResponse toReport(VatReport report) {
        return new VatReportResponse(report.getId(), report.getLegalEntityId(), report.getPeriodStart(),
                report.getPeriodEnd(), report.getStatus(), report.getOutputVat(), report.getInputVat(),
                report.getNetVat(), report.getGeneratedAt(), report.getFinalizedAt());
    }
}
