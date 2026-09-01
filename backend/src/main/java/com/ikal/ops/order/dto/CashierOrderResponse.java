package com.ikal.ops.order.dto;

import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import java.util.UUID;

public record CashierOrderResponse(
        UUID id,
        String orderNumber,
        OrderStatus status,
        UUID brandId,
        UUID outletId,
        String subtotal,
        String discountTotal,
        String taxTotal,
        String grandTotal,
        String currency,
        PaymentSummary payment,
        BillPrintSummary billPrint) {

    public record PaymentSummary(
            UUID id, PaymentMethod method, PaymentStatus status, String amount, String currency) {
    }

    public record BillPrintSummary(
            UUID jobId, String status, String printerName) {
    }
}
