package com.ikal.ops.vat.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import java.math.RoundingMode;
import java.util.Locale;

@Entity
@Table(name = "tax_codes")
public class TaxCode extends IkalScopedEntity {
    @Column(name = "legal_entity_id", nullable = false, updatable = false)
    private UUID legalEntityId;
    @Column(name = "code", nullable = false, length = 40)
    private String code;
    @Column(name = "rate", nullable = false, precision = 9, scale = 6)
    private BigDecimal rate;
    @Column(name = "tax_type", nullable = false, length = 40)
    private String taxType;
    @Column(name = "category", nullable = false, length = 8)
    private String category;
    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;
    @Column(name = "valid_to")
    private LocalDate validTo;
    @Column(name = "status", nullable = false, length = 30)
    private String status;

    protected TaxCode() {
    }

    public TaxCode(UUID companyId, UUID legalEntityId, String code, BigDecimal rate,
            String taxType, String category, LocalDate validFrom, LocalDate validTo, String status) {
        super(companyId);
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId is required");
        this.code = normalized(code, "code", 40);
        update(rate, taxType, category, validFrom, validTo, status);
    }

    public void update(BigDecimal rate, String taxType, String category, LocalDate validFrom,
            LocalDate validTo, String status) {
        if (rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0
                || rate.scale() > 6) throw new IllegalArgumentException("tax rate must be between 0 and 1");
        if (validFrom == null || validTo != null && validTo.isBefore(validFrom))
            throw new IllegalArgumentException("tax-code validity is invalid");
        this.rate = rate.setScale(6, RoundingMode.UNNECESSARY);
        this.taxType = oneOf(taxType, "VAT", "EXEMPT", "ZERO_RATED", "OUT_OF_SCOPE");
        this.category = oneOf(category, "S", "Z", "E", "O");
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.status = oneOf(status, "ACTIVE", "INACTIVE");
    }

    public UUID getLegalEntityId() { return legalEntityId; }
    public String getCode() { return code; }
    public BigDecimal getRate() { return rate; }
    public String getTaxType() { return taxType; }
    public String getCategory() { return category; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidTo() { return validTo; }
    public String getStatus() { return status; }

    private static String oneOf(String value, String... accepted) {
        String normalized = normalized(value, "value", 40);
        for (String candidate : accepted) if (candidate.equals(normalized)) return normalized;
        throw new IllegalArgumentException("unsupported tax-code value");
    }
    private static String normalized(String value, String field, int max) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() > max) throw new IllegalArgumentException(field + " is too long");
        return normalized;
    }
}
