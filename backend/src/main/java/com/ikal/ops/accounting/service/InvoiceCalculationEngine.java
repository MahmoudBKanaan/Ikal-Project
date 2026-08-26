package com.ikal.ops.accounting.service;

import com.ikal.ops.accounting.domain.InvoiceProblemCode;
import com.ikal.ops.accounting.domain.InvoiceProblemException;
import com.ikal.ops.accounting.money.InvoiceRounding;
import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.vat.domain.TaxCode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Builds invoice totals exclusively from immutable order snapshots.
 */
@Component
public class InvoiceCalculationEngine {

    public InvoiceCalculation calculate(Order order, List<OrderItem> items, TaxCode taxCode) {
        Objects.requireNonNull(order, "order is required");
        if (items == null || items.isEmpty()) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_DATA_INCOMPLETE);
        }
        BigDecimal snapshotSubtotal = MoneyValues.requireNonNegative(order.getSubtotal());
        BigDecimal snapshotDiscount = MoneyValues.requireNonNegative(order.getDiscountTotal());
        BigDecimal snapshotDelivery = MoneyValues.requireNonNegative(order.getDeliveryFee());
        BigDecimal snapshotTax = MoneyValues.requireNonNegative(order.getTaxTotal());
        BigDecimal snapshotGrand = MoneyValues.requireNonNegative(order.getGrandTotal());
        if (order.getCurrency() == null || order.getCurrency().isBlank()) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_DATA_INCOMPLETE);
        }

        BigDecimal lineGrossSum = InvoiceRounding.store(BigDecimal.ZERO);
        List<BigDecimal> grosses = new ArrayList<>(items.size());
        for (OrderItem item : items) {
            if (item.getItemNameSnapshotAr() == null || item.getItemNameSnapshotEn() == null
                    || item.getQuantity() == null || item.getUnitPrice() == null) {
                throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_DATA_INCOMPLETE);
            }
            BigDecimal quantity = BigDecimal.valueOf(item.getQuantity());
            BigDecimal gross = InvoiceRounding.store(item.getUnitPrice().multiply(quantity));
            if (!InvoiceRounding.presentationEquals(gross, item.getTotalPrice())) {
                throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_DATA_INCOMPLETE);
            }
            grosses.add(gross);
            lineGrossSum = InvoiceRounding.store(lineGrossSum.add(gross));
        }
        if (!InvoiceRounding.presentationEquals(lineGrossSum, snapshotSubtotal)) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_DATA_INCOMPLETE);
        }

        BigDecimal remainingDiscount = snapshotDiscount;
        BigDecimal remainingTax = snapshotTax;
        String category = taxCode == null ? inferCategory(snapshotTax, snapshotSubtotal) : taxCode.getCategory();
        BigDecimal rate = taxCode == null
                ? inferRate(snapshotTax, snapshotSubtotal, snapshotDiscount, snapshotDelivery)
                : taxCode.getRate();

        InvoiceCalculation.Builder builder = InvoiceCalculation.builder()
                .taxExclusiveTotal(InvoiceRounding.store(snapshotSubtotal.subtract(snapshotDiscount).add(snapshotDelivery)))
                .lineDiscountTotal(InvoiceRounding.store(BigDecimal.ZERO))
                .orderDiscountTotal(snapshotDiscount)
                .deliveryCharge(snapshotDelivery)
                .taxTotal(snapshotTax)
                .taxInclusiveTotal(snapshotGrand)
                .prepaidAmount(InvoiceRounding.store(BigDecimal.ZERO))
                .payableAmount(snapshotGrand)
                .vatCategory(category)
                .vatRate(rate);

        BigDecimal allocatedExclusive = InvoiceRounding.store(BigDecimal.ZERO);
        BigDecimal allocatedTax = InvoiceRounding.store(BigDecimal.ZERO);
        for (int index = 0; index < items.size(); index++) {
            OrderItem item = items.get(index);
            boolean last = index == items.size() - 1;
            BigDecimal gross = grosses.get(index);
            BigDecimal share = snapshotSubtotal.signum() == 0
                    ? InvoiceRounding.store(BigDecimal.ZERO)
                    : InvoiceRounding.store(snapshotDiscount.multiply(gross)
                            .divide(snapshotSubtotal, 4, RoundingMode.HALF_UP));
            if (last) {
                share = remainingDiscount;
            } else {
                remainingDiscount = InvoiceRounding.store(remainingDiscount.subtract(share));
            }
            BigDecimal taxable = InvoiceRounding.store(gross.subtract(share));
            BigDecimal vat = last
                    ? remainingTax
                    : allocateTax(taxable, snapshotSubtotal.subtract(snapshotDiscount), snapshotTax);
            if (!last) {
                remainingTax = InvoiceRounding.store(remainingTax.subtract(vat));
            }
            BigDecimal inclusive = InvoiceRounding.store(taxable.add(vat));
            allocatedExclusive = InvoiceRounding.store(allocatedExclusive.add(taxable));
            allocatedTax = InvoiceRounding.store(allocatedTax.add(vat));
            builder.addLine(new InvoiceCalculation.Line(
                    item.getId(), item.getItemNameSnapshotAr(), item.getItemNameSnapshotEn(),
                    BigDecimal.valueOf(item.getQuantity()).setScale(3, RoundingMode.UNNECESSARY),
                    "PCE", InvoiceRounding.store(item.getUnitPrice()), gross, share, taxable,
                    category, rate, vat, inclusive, InvoiceRounding.store(BigDecimal.ZERO)));
        }

        BigDecimal deliveryTaxable = snapshotDelivery;
        BigDecimal expectedExclusive = InvoiceRounding.store(
                snapshotSubtotal.subtract(snapshotDiscount).add(snapshotDelivery));
        if (!InvoiceRounding.presentationEquals(allocatedExclusive.add(deliveryTaxable), expectedExclusive)
                || !InvoiceRounding.presentationEquals(allocatedTax, snapshotTax)
                || !InvoiceRounding.presentationEquals(
                        expectedExclusive.add(snapshotTax), snapshotGrand)) {
            throw new InvoiceProblemException(InvoiceProblemCode.RECEIPT_DATA_INCOMPLETE);
        }

        String exemptionCode = "Z".equals(category) ? "VATEX-SA-35" : null;
        String exemptionReason = "Z".equals(category) ? "Order snapshot recorded zero VAT" : null;
        builder.addTaxGroup(new InvoiceCalculation.TaxGroup(
                category, rate, expectedExclusive, snapshotTax, exemptionCode, exemptionReason));
        return builder.build();
    }

    private static BigDecimal allocateTax(BigDecimal taxable, BigDecimal taxableBase, BigDecimal taxTotal) {
        if (taxableBase.signum() == 0) {
            return InvoiceRounding.store(BigDecimal.ZERO);
        }
        return InvoiceRounding.store(taxTotal.multiply(taxable)
                .divide(taxableBase, 4, RoundingMode.HALF_UP));
    }

    private static String inferCategory(BigDecimal tax, BigDecimal subtotal) {
        if (tax.signum() == 0 && subtotal.signum() > 0) {
            return "Z";
        }
        return "S";
    }

    private static BigDecimal inferRate(BigDecimal tax, BigDecimal subtotal, BigDecimal discount,
            BigDecimal delivery) {
        BigDecimal base = subtotal.subtract(discount).add(delivery);
        if (base.signum() == 0 || tax.signum() == 0) {
            return BigDecimal.ZERO.setScale(6);
        }
        return tax.divide(base, 6, RoundingMode.HALF_UP);
    }
}
