package com.ikal.ops.delivery.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeliveryStateMachineTest {
    @Test
    void followsAssignmentPickupDispatchAndDeliveryLifecycle() {
        Delivery delivery = new Delivery(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, null);
        UUID courierId = UUID.randomUUID();
        assertThat(delivery.assign(courierId)).isEqualTo(DeliveryStatus.UNASSIGNED);
        assertThat(delivery.markPickedUp(Instant.parse("2026-08-20T10:00:00Z"))).isEqualTo(DeliveryStatus.ASSIGNED);
        delivery.updateLocation(new BigDecimal("18.216400"), new BigDecimal("42.505300"), Instant.parse("2026-08-20T10:01:00Z"));
        assertThat(delivery.markOutForDelivery(Instant.parse("2026-08-20T10:02:00Z"))).isEqualTo(DeliveryStatus.PICKED_UP);
        assertThat(delivery.markDelivered(Instant.parse("2026-08-20T10:30:00Z"))).isEqualTo(DeliveryStatus.OUT_FOR_DELIVERY);
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThatThrownBy(() -> delivery.markFailed(Instant.now(), "late"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsClientLocationBeforeCourierPickupAndStaleLocations() {
        Delivery delivery = new Delivery(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, null);
        assertThatThrownBy(() -> delivery.updateLocation(BigDecimal.ZERO, BigDecimal.ZERO, Instant.now()))
                .isInstanceOf(IllegalStateException.class);
        delivery.assign(UUID.randomUUID());
        delivery.markPickedUp(Instant.parse("2026-08-20T10:00:00Z"));
        delivery.updateLocation(BigDecimal.ONE, BigDecimal.ONE, Instant.parse("2026-08-20T10:05:00Z"));
        assertThatThrownBy(() -> delivery.updateLocation(BigDecimal.ONE, BigDecimal.ONE, Instant.parse("2026-08-20T10:04:00Z")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("older");
    }

    @Test
    void reassignsActiveDeliveryWithoutResettingItsLifecycleStatus() {
        Delivery delivery = new Delivery(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, null);
        UUID originalCourierId = UUID.randomUUID();
        UUID replacementCourierId = UUID.randomUUID();
        delivery.assign(originalCourierId);
        delivery.markPickedUp(Instant.parse("2026-08-20T10:00:00Z"));

        assertThat(delivery.assign(replacementCourierId)).isEqualTo(DeliveryStatus.PICKED_UP);
        assertThat(delivery.getCourierId()).isEqualTo(replacementCourierId);
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.PICKED_UP);
    }

    @Test
    void courierCannotBeAssignedUnlessActiveAndAvailable() {
        Courier courier = new Courier(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                "COURIER-1", "Synthetic Courier", "+966500000001",
                CarrierVehicleType.MOTORCYCLE, "TEST-001", null, true, 10, 1);
        courier.recordAssignment(1, Instant.now());
        assertThat(courier.getAvailability()).isEqualTo(CourierAvailability.ASSIGNED);
        assertThat(courier.canAcceptAutomaticAssignment(1)).isFalse();
        assertThatThrownBy(() -> courier.recordAssignment(2, Instant.now()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> courier.update(courier.getOutletId(), courier.getDisplayName(),
                courier.getWhatsappNumber(), courier.getVehicleType(), null, null, true, 10, 1,
                CourierStatus.ACTIVE, CourierAvailability.ASSIGNED, 2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("capacity");
        courier.release(0);
        assertThat(courier.getAvailability()).isEqualTo(CourierAvailability.AVAILABLE);
    }
}
