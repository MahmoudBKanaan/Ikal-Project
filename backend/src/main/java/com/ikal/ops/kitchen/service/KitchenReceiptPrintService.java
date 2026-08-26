package com.ikal.ops.kitchen.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Creates one durable, idempotent kitchen receipt job per accepted order. */
@Service
public class KitchenReceiptPrintService {
    private final JdbcTemplate jdbc;
    private final OrderRepository orders;
    private final OrderItemRepository items;

    public KitchenReceiptPrintService(JdbcTemplate jdbc, OrderRepository orders,
            OrderItemRepository items) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.orders = Objects.requireNonNull(orders);
        this.items = Objects.requireNonNull(items);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enqueue(UUID orderId, UUID companyId) {
        Order order = orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId)
                .orElseThrow(() -> new IllegalStateException("order is unavailable for printing"));
        PrinterTarget target = jdbc.query("""
                SELECT id,host,port FROM outlet_kitchen_printer_settings
                WHERE ikal_company_id=? AND outlet_id=? AND enabled=true AND deleted_at IS NULL
                """, (rs, row) -> new PrinterTarget(rs.getObject("id", UUID.class),
                        rs.getString("host"), rs.getInt("port")),
                companyId, order.getOutletId()).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Kitchen printer is not configured for this outlet"));
        List<OrderItem> lines = items.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId);
        if (lines.isEmpty()) throw new IllegalStateException("order has no printable items");
        jdbc.update("""
                INSERT INTO kitchen_print_jobs
                  (id,ikal_company_id,outlet_id,order_id,printer_setting_id,
                   printer_host,printer_port,payload)
                VALUES (?,?,?,?,?,?,?,?)
                ON CONFLICT (order_id) DO NOTHING
                """, UUID.randomUUID(), companyId, order.getOutletId(), orderId,
                target.id(), target.host(), target.port(), payload(order, lines));
    }

    private String payload(Order order, List<OrderItem> lines) {
        StringBuilder value = new StringBuilder();
        value.append("IKAL KITCHEN\nORDER ").append(safeLine(order.getOrderNumber())).append('\n');
        value.append("TYPE ").append(order.getOrderType()).append("\n----------------\n");
        for (OrderItem line : lines) {
            value.append(line.getQuantity()).append(" x ")
                    .append(safeLine(line.getItemNameSnapshotEn())).append('\n');
        }
        if (order.getCustomerNote() != null) {
            value.append("----------------\nNOTE: ").append(safeLine(order.getCustomerNote())).append('\n');
        }
        value.append("----------------\n");
        return value.toString();
    }

    static String safeLine(String value) {
        return value.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").trim();
    }

    private record PrinterTarget(UUID id, String host, int port) { }
}
