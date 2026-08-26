package com.ikal.ops.payment.dto;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import java.time.Instant;
import java.util.UUID;

/** Privacy-minimal payment attempt projection for management reconciliation. */
public record ManagementPaymentSummary(
        UUID id,
        UUID orderId,
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId,
        PaymentMethod method,
        PaymentStatus status,
        String amount,
        String currency,
        String provider,
        String providerPaymentId,
        String providerReference,
        Instant createdAt,
        Instant updatedAt) {

    public static ManagementPaymentSummary from(Payment payment, Order order) {
        return new ManagementPaymentSummary(
                payment.getId(), payment.getOrderId(), order.getLegalEntityId(),
                order.getBrandId(), order.getOutletId(), order.getKitchenId(),
                payment.getMethod(), payment.getStatus(), payment.getAmount().toPlainString(),
                payment.getCurrency(), payment.getProvider(), payment.getProviderPaymentId(),
                payment.getProviderReference(), payment.getCreatedAt(), payment.getUpdatedAt());
    }
}
