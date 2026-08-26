package com.ikal.ops.vat.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "vat_reports")
public class VatReport extends IkalScopedEntity {
    @Column(name = "legal_entity_id", nullable = false, updatable = false)
    private UUID legalEntityId;
    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;
    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "output_vat", nullable = false, precision = 19, scale = 4)
    private BigDecimal outputVat;
    @Column(name = "input_vat", nullable = false, precision = 19, scale = 4)
    private BigDecimal inputVat;
    @Column(name = "net_vat", nullable = false, precision = 19, scale = 4)
    private BigDecimal netVat;
    @Column(name = "generated_at")
    private Instant generatedAt;
    @Column(name = "finalized_at")
    private Instant finalizedAt;

    protected VatReport() {
    }

    public VatReport(UUID companyId, UUID legalEntityId, LocalDate periodStart, LocalDate periodEnd) {
        super(companyId);
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId is required");
        this.periodStart = Objects.requireNonNull(periodStart, "periodStart is required");
        if (periodEnd == null || periodEnd.isBefore(periodStart))
            throw new IllegalArgumentException("VAT report period is invalid");
        this.periodEnd = periodEnd;
        this.status = "DRAFT";
        this.outputVat = BigDecimal.ZERO.setScale(4);
        this.inputVat = BigDecimal.ZERO.setScale(4);
        this.netVat = BigDecimal.ZERO.setScale(4);
    }

    public void applyTotals(BigDecimal outputVat, BigDecimal inputVat, Instant generatedAt) {
        if (!"DRAFT".equals(status)) throw new IllegalStateException("VAT report was already generated");
        if (outputVat == null || inputVat == null || outputVat.signum() < 0 || inputVat.signum() < 0)
            throw new IllegalArgumentException("VAT totals cannot be negative");
        this.outputVat = outputVat;
        this.inputVat = inputVat;
        this.netVat = outputVat.subtract(inputVat);
        this.generatedAt = generatedAt;
        this.status = "GENERATED";
    }

    public void finalizeReport(Instant finalizedAt) {
        if (!"GENERATED".equals(status)) {
            throw new IllegalStateException("VAT report must be generated before finalize");
        }
        this.finalizedAt = finalizedAt;
        this.status = "FINALIZED";
    }

    public UUID getLegalEntityId() { return legalEntityId; }
    public LocalDate getPeriodStart() { return periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public String getStatus() { return status; }
    public BigDecimal getOutputVat() { return outputVat; }
    public BigDecimal getInputVat() { return inputVat; }
    public BigDecimal getNetVat() { return netVat; }
    public Instant getGeneratedAt() { return generatedAt; }
    public Instant getFinalizedAt() { return finalizedAt; }
}
