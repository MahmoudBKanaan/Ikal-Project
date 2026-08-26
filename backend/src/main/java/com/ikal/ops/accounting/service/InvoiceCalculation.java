package com.ikal.ops.accounting.service;

import com.ikal.ops.accounting.money.InvoiceRounding;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Immutable invoice calculation produced from an order snapshot. */
public record InvoiceCalculation(
        BigDecimal taxExclusiveTotal,
        BigDecimal lineDiscountTotal,
        BigDecimal orderDiscountTotal,
        BigDecimal deliveryCharge,
        BigDecimal taxTotal,
        BigDecimal taxInclusiveTotal,
        BigDecimal prepaidAmount,
        BigDecimal payableAmount,
        String vatCategory,
        BigDecimal vatRate,
        List<Line> lines,
        List<TaxGroup> taxGroups) {

    public InvoiceCalculation {
        lines = List.copyOf(lines);
        taxGroups = List.copyOf(taxGroups);
    }

    public record Line(
            java.util.UUID orderItemId,
            String nameAr,
            String nameEn,
            BigDecimal quantity,
            String unit,
            BigDecimal unitPriceExclusive,
            BigDecimal grossAmount,
            BigDecimal lineDiscount,
            BigDecimal taxableAmount,
            String vatCategory,
            BigDecimal vatRate,
            BigDecimal vatAmount,
            BigDecimal totalInclusive,
            BigDecimal roundingAdjustment) {
    }

    public record TaxGroup(
            String vatCategory,
            BigDecimal vatRate,
            BigDecimal taxableAmount,
            BigDecimal taxAmount,
            String exemptionReasonCode,
            String exemptionReason) {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private BigDecimal taxExclusiveTotal = InvoiceRounding.store(BigDecimal.ZERO);
        private BigDecimal lineDiscountTotal = InvoiceRounding.store(BigDecimal.ZERO);
        private BigDecimal orderDiscountTotal = InvoiceRounding.store(BigDecimal.ZERO);
        private BigDecimal deliveryCharge = InvoiceRounding.store(BigDecimal.ZERO);
        private BigDecimal taxTotal = InvoiceRounding.store(BigDecimal.ZERO);
        private BigDecimal taxInclusiveTotal = InvoiceRounding.store(BigDecimal.ZERO);
        private BigDecimal prepaidAmount = InvoiceRounding.store(BigDecimal.ZERO);
        private BigDecimal payableAmount = InvoiceRounding.store(BigDecimal.ZERO);
        private String vatCategory = "S";
        private BigDecimal vatRate = new BigDecimal("0.150000");
        private final List<Line> lines = new ArrayList<>();
        private final List<TaxGroup> taxGroups = new ArrayList<>();

        public Builder taxExclusiveTotal(BigDecimal value) { this.taxExclusiveTotal = value; return this; }
        public Builder lineDiscountTotal(BigDecimal value) { this.lineDiscountTotal = value; return this; }
        public Builder orderDiscountTotal(BigDecimal value) { this.orderDiscountTotal = value; return this; }
        public Builder deliveryCharge(BigDecimal value) { this.deliveryCharge = value; return this; }
        public Builder taxTotal(BigDecimal value) { this.taxTotal = value; return this; }
        public Builder taxInclusiveTotal(BigDecimal value) { this.taxInclusiveTotal = value; return this; }
        public Builder prepaidAmount(BigDecimal value) { this.prepaidAmount = value; return this; }
        public Builder payableAmount(BigDecimal value) { this.payableAmount = value; return this; }
        public Builder vatCategory(String value) { this.vatCategory = value; return this; }
        public Builder vatRate(BigDecimal value) { this.vatRate = value; return this; }
        public Builder addLine(Line line) { this.lines.add(line); return this; }
        public Builder addTaxGroup(TaxGroup group) { this.taxGroups.add(group); return this; }

        public InvoiceCalculation build() {
            return new InvoiceCalculation(
                    taxExclusiveTotal, lineDiscountTotal, orderDiscountTotal, deliveryCharge,
                    taxTotal, taxInclusiveTotal, prepaidAmount, payableAmount, vatCategory,
                    vatRate, lines, taxGroups);
        }
    }
}
