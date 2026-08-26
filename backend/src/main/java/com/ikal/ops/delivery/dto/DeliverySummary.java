package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.order.domain.Order;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DeliverySummary(UUID id, UUID orderId, String orderNumber, UUID legalEntityId,
        UUID brandId, UUID outletId, UUID kitchenId, UUID zoneId, UUID courierId,
        DeliveryStatus status, Instant estimatedDeliveryAt, Instant pickedUpAt,
        Instant outForDeliveryAt, Instant deliveredAt, Instant failedAt, String failureReason,
        BigDecimal latestLatitude, BigDecimal latestLongitude, Instant latestLocationAt,
        List<DeliveryAction> validActions, long version) {
    public static DeliverySummary from(Delivery delivery, Order order, List<DeliveryAction> actions) {
        return new DeliverySummary(delivery.getId(), delivery.getOrderId(), order.getOrderNumber(),
                order.getLegalEntityId(), order.getBrandId(), delivery.getOutletId(), order.getKitchenId(),
                delivery.getZoneId(), delivery.getCourierId(), delivery.getStatus(),
                delivery.getEstimatedDeliveryAt(), delivery.getPickedUpAt(),
                delivery.getOutForDeliveryAt(), delivery.getDeliveredAt(), delivery.getFailedAt(),
                delivery.getFailureReason(), delivery.getLatestLatitude(), delivery.getLatestLongitude(),
                delivery.getLatestLocationAt(), actions, delivery.getVersion());
    }
}
