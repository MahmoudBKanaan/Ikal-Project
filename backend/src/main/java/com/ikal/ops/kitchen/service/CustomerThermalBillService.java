package com.ikal.ops.kitchen.service;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.kitchen.dto.ThermalBillPrintResult;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.payment.domain.Payment;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Creates one durable 80 mm customer bill per cashier order. */
@Service
public class CustomerThermalBillService {
    static final int PAPER_COLUMNS = 42;
    private static final String RULE = "-".repeat(PAPER_COLUMNS);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("Asia/Riyadh"));

    private final JdbcTemplate jdbc;
    private final OrderItemRepository orderItems;
    private final BrandRepository brands;
    private final OutletRepository outlets;

    public CustomerThermalBillService(JdbcTemplate jdbc,
            OrderItemRepository orderItems,
            BrandRepository brands,
            OutletRepository outlets) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.orderItems = Objects.requireNonNull(orderItems);
        this.brands = Objects.requireNonNull(brands);
        this.outlets = Objects.requireNonNull(outlets);
    }

    /**
     * Persists the bill before the surrounding order transaction commits. Missing or disabled
     * printer settings leave the bill pending; enabling an outlet printer later releases it.
     */
    public ThermalBillPrintResult create(Order order, Payment payment) {
        Objects.requireNonNull(order, "order is required");
        if (order.getOutletId() == null) {
            throw new IllegalStateException("A cashier bill requires an outlet");
        }
        ExistingBill existing = find(order.getId());
        if (existing == null) {
            List<OrderItem> lines = orderItems
                    .findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(order.getId());
            if (lines.isEmpty()) throw new IllegalStateException("order has no billable items");
            Brand brand = brands.findAccessibleById(order.getBrandId())
                    .orElseThrow(() -> new IllegalStateException("order brand is unavailable"));
            Outlet outlet = outlets.findAccessibleById(order.getOutletId())
                    .orElseThrow(() -> new IllegalStateException("order outlet is unavailable"));
            UUID jobId = UUID.randomUUID();
            jdbc.update("""
                    INSERT INTO customer_thermal_bill_jobs
                      (id,ikal_company_id,outlet_id,order_id,payload)
                    VALUES (?,?,?,?,?)
                    ON CONFLICT (order_id) DO NOTHING
                    """, jobId, order.getIkalCompanyId(), order.getOutletId(), order.getId(),
                    payload(order, payment, lines, brand.getNameEn(), outlet.getNameEn()));
            existing = find(order.getId());
        }
        Printer printer = printer(order.getIkalCompanyId(), order.getOutletId());
        String status = switch (existing.status()) {
            case "PRINTED" -> "PRINTED";
            case "FAILED" -> printer == null ? "WAITING_FOR_PRINTER" : "RETRYING";
            default -> printer == null ? "WAITING_FOR_PRINTER" : "QUEUED";
        };
        return new ThermalBillPrintResult(
                existing.id(), status, printer == null ? null : printer.displayName());
    }

    static String payload(Order order, Payment payment, List<OrderItem> lines,
            String brandName, String outletName) {
        StringBuilder bill = new StringBuilder();
        bill.append(center(brandName)).append('\n');
        bill.append(center(outletName)).append('\n');
        bill.append(center("CUSTOMER BILL")).append('\n');
        bill.append(RULE).append('\n');
        bill.append(pair("Order", order.getOrderNumber())).append('\n');
        bill.append(pair("Date", DATE_TIME.format(order.getPlacedAt()))).append('\n');
        bill.append(pair("Type", order.getOrderType().name().replace('_', ' '))).append('\n');
        if (order.getGuestFullName() != null) {
            bill.append(pair("Customer", order.getGuestFullName())).append('\n');
        }
        bill.append(RULE).append('\n');
        for (OrderItem line : lines) {
            bill.append(fit(line.getQuantity() + " x " + safe(line.getItemNameSnapshotEn())))
                    .append('\n');
            bill.append(right(money(line.getTotalPrice(), order.getCurrency()))).append('\n');
        }
        bill.append(RULE).append('\n');
        bill.append(pair("Subtotal", money(order.getSubtotal(), order.getCurrency()))).append('\n');
        if (order.getDiscountTotal().signum() > 0) {
            bill.append(pair("Discount", "-" + money(order.getDiscountTotal(), order.getCurrency())))
                    .append('\n');
        }
        if (order.getDeliveryFee().signum() > 0) {
            bill.append(pair("Delivery", money(order.getDeliveryFee(), order.getCurrency())))
                    .append('\n');
        }
        bill.append(pair("VAT", money(order.getTaxTotal(), order.getCurrency()))).append('\n');
        bill.append(RULE).append('\n');
        bill.append(pair("TOTAL", money(order.getGrandTotal(), order.getCurrency()))).append('\n');
        bill.append(pair("Payment", payment == null ? "NO PAYMENT" : payment.getMethod().name()))
                .append('\n');
        bill.append(RULE).append('\n');
        bill.append(center("Thank you")).append("\n\n\n");
        return bill.toString();
    }

    private ExistingBill find(UUID orderId) {
        return jdbc.query("""
                SELECT id,status FROM customer_thermal_bill_jobs WHERE order_id=?
                """, this::bill, orderId).stream().findFirst().orElse(null);
    }

    private Printer printer(UUID companyId, UUID outletId) {
        return jdbc.query("""
                SELECT display_name FROM outlet_kitchen_printer_settings
                WHERE ikal_company_id=? AND outlet_id=? AND enabled=true AND deleted_at IS NULL
                """, (rs, row) -> new Printer(rs.getString("display_name")),
                companyId, outletId).stream().findFirst().orElse(null);
    }

    private ExistingBill bill(ResultSet rs, int row) throws SQLException {
        return new ExistingBill(rs.getObject("id", UUID.class), rs.getString("status"));
    }

    private static String money(BigDecimal value, String currency) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString() + " " + safe(currency);
    }

    private static String pair(String label, String value) {
        String left = fit(label);
        String right = fit(value);
        int gap = PAPER_COLUMNS - left.length() - right.length();
        if (gap < 1) return fit(left + " " + right);
        return left + " ".repeat(gap) + right;
    }

    private static String center(String value) {
        String text = fit(value);
        return " ".repeat(Math.max(0, (PAPER_COLUMNS - text.length()) / 2)) + text;
    }

    private static String right(String value) {
        String text = fit(value);
        return " ".repeat(Math.max(0, PAPER_COLUMNS - text.length())) + text;
    }

    private static String fit(String value) {
        String text = safe(value);
        return text.length() <= PAPER_COLUMNS ? text : text.substring(0, PAPER_COLUMNS);
    }

    static String safe(String value) {
        if (value == null) return "";
        return value.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").trim();
    }

    private record ExistingBill(UUID id, String status) { }
    private record Printer(String displayName) { }
}
