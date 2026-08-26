package com.ikal.ops.accounting.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "invoice_tax_subtotals")
public class InvoiceTaxSubtotal extends BaseEntity {
    @Column(name = "invoice_id", nullable = false, updatable = false)
    private UUID invoiceId;
    @Column(name = "vat_category", nullable = false, updatable = false, length = 8)
    private String vatCategory;
    @Column(name = "vat_rate", nullable = false, updatable = false, precision = 9, scale = 6)
    private BigDecimal vatRate;
    @Column(name = "taxable_amount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal taxableAmount;
    @Column(name = "tax_amount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal taxAmount;
    @Column(name = "exemption_reason_code", updatable = false, length = 40)
    private String exemptionReasonCode;
    @Column(name = "exemption_reason", updatable = false, length = 255)
    private String exemptionReason;

    protected InvoiceTaxSubtotal() {
    }

    public InvoiceTaxSubtotal(UUID invoiceId, String vatCategory, BigDecimal vatRate,
            BigDecimal taxableAmount, BigDecimal taxAmount, String exemptionReasonCode,
            String exemptionReason) {
        this.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId is required");
        this.vatCategory = vatCategory;
        this.vatRate = vatRate;
        this.taxableAmount = taxableAmount;
        this.taxAmount = taxAmount;
        this.exemptionReasonCode = exemptionReasonCode;
        this.exemptionReason = exemptionReason;
    }

    public UUID getInvoiceId() { return invoiceId; }
    public String getVatCategory() { return vatCategory; }
    public BigDecimal getVatRate() { return vatRate; }
    public BigDecimal getTaxableAmount() { return taxableAmount; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public String getExemptionReasonCode() { return exemptionReasonCode; }
    public String getExemptionReason() { return exemptionReason; }
}
