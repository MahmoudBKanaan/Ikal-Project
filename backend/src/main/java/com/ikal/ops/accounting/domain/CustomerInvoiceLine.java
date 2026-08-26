package com.ikal.ops.accounting.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "customer_invoice_lines")
public class CustomerInvoiceLine extends BaseEntity {
    @Column(name = "invoice_id", nullable = false, updatable = false)
    private UUID invoiceId;
    @Column(name = "order_item_id", updatable = false)
    private UUID orderItemId;
    @Column(name = "line_number", nullable = false, updatable = false)
    private int lineNumber;
    @Column(name = "item_name_ar", nullable = false, updatable = false, length = 255)
    private String itemNameAr;
    @Column(name = "item_name_en", nullable = false, updatable = false, length = 255)
    private String itemNameEn;
    @Column(name = "quantity", nullable = false, updatable = false, precision = 12, scale = 3)
    private BigDecimal quantity;
    @Column(name = "unit", nullable = false, updatable = false, length = 16)
    private String unit;
    @Column(name = "unit_price_exclusive", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal unitPriceExclusive;
    @Column(name = "gross_amount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal grossAmount;
    @Column(name = "line_discount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal lineDiscount;
    @Column(name = "taxable_amount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal taxableAmount;
    @Column(name = "vat_category", nullable = false, updatable = false, length = 8)
    private String vatCategory;
    @Column(name = "vat_rate", nullable = false, updatable = false, precision = 9, scale = 6)
    private BigDecimal vatRate;
    @Column(name = "vat_amount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal vatAmount;
    @Column(name = "total_inclusive", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal totalInclusive;
    @Column(name = "rounding_adjustment", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal roundingAdjustment;

    protected CustomerInvoiceLine() {
    }

    public CustomerInvoiceLine(UUID invoiceId, UUID orderItemId, int lineNumber,
            String itemNameAr, String itemNameEn, BigDecimal quantity, String unit,
            BigDecimal unitPriceExclusive, BigDecimal grossAmount, BigDecimal lineDiscount,
            BigDecimal taxableAmount, String vatCategory, BigDecimal vatRate,
            BigDecimal vatAmount, BigDecimal totalInclusive, BigDecimal roundingAdjustment) {
        this.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId is required");
        this.orderItemId = orderItemId;
        this.lineNumber = lineNumber;
        this.itemNameAr = itemNameAr;
        this.itemNameEn = itemNameEn;
        this.quantity = quantity;
        this.unit = unit;
        this.unitPriceExclusive = unitPriceExclusive;
        this.grossAmount = grossAmount;
        this.lineDiscount = lineDiscount;
        this.taxableAmount = taxableAmount;
        this.vatCategory = vatCategory;
        this.vatRate = vatRate;
        this.vatAmount = vatAmount;
        this.totalInclusive = totalInclusive;
        this.roundingAdjustment = roundingAdjustment;
    }

    public UUID getInvoiceId() { return invoiceId; }
    public UUID getOrderItemId() { return orderItemId; }
    public int getLineNumber() { return lineNumber; }
    public String getItemNameAr() { return itemNameAr; }
    public String getItemNameEn() { return itemNameEn; }
    public BigDecimal getQuantity() { return quantity; }
    public String getUnit() { return unit; }
    public BigDecimal getUnitPriceExclusive() { return unitPriceExclusive; }
    public BigDecimal getGrossAmount() { return grossAmount; }
    public BigDecimal getLineDiscount() { return lineDiscount; }
    public BigDecimal getTaxableAmount() { return taxableAmount; }
    public String getVatCategory() { return vatCategory; }
    public BigDecimal getVatRate() { return vatRate; }
    public BigDecimal getVatAmount() { return vatAmount; }
    public BigDecimal getTotalInclusive() { return totalInclusive; }
    public BigDecimal getRoundingAdjustment() { return roundingAdjustment; }
}
