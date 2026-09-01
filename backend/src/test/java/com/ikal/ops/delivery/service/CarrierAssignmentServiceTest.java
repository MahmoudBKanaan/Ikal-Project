package com.ikal.ops.delivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.delivery.domain.CarrierAssignmentPolicy;
import com.ikal.ops.delivery.domain.CarrierAssignmentStrategy;
import com.ikal.ops.delivery.domain.CarrierVehicleType;
import com.ikal.ops.delivery.domain.CarrierZoneEligibility;
import com.ikal.ops.delivery.domain.Courier;
import com.ikal.ops.delivery.domain.CourierStatus;
import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.domain.DeliveryGeometryType;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.domain.DeliveryZone;
import com.ikal.ops.delivery.domain.DeliveryZoneStatus;
import com.ikal.ops.delivery.repository.CarrierAssignmentPolicyRepository;
import com.ikal.ops.delivery.repository.CarrierWhatsAppDispatchRepository;
import com.ikal.ops.delivery.repository.CarrierZoneEligibilityRepository;
import com.ikal.ops.delivery.repository.CourierRepository;
import com.ikal.ops.delivery.repository.DeliveryRepository;
import com.ikal.ops.delivery.repository.DeliveryStatusHistoryRepository;
import com.ikal.ops.delivery.repository.DeliveryZoneRepository;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.order.domain.Order;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CarrierAssignmentServiceTest {
    private static final Instant NOW = Instant.parse("2026-08-26T12:00:00Z");

    @Test
    void choosesLeastLoadedEligibleCarrierAndRespectsCapacity() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID deliveryId = UUID.randomUUID();
        UUID zoneId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Courier busier = carrier(companyId, outletId, "BUSIER", 1, 3);
        Courier lessBusy = carrier(companyId, outletId, "LESS-BUSY", 100, 2);
        setId(busier, UUID.randomUUID());
        setId(lessBusy, UUID.randomUUID());
        Delivery delivery = new Delivery(companyId, orderId, outletId, zoneId, null);
        setId(delivery, deliveryId);
        DeliveryZone zone = zone(companyId, outletId, zoneId);
        Order order = mock(Order.class);
        when(order.getId()).thenReturn(orderId);
        when(order.getIkalCompanyId()).thenReturn(companyId);
        when(order.getOutletId()).thenReturn(outletId);
        when(order.getDeliveryLatitude()).thenReturn(new BigDecimal("18.216400"));
        when(order.getDeliveryLongitude()).thenReturn(new BigDecimal("42.505300"));

        CourierRepository carriers = mock(CourierRepository.class);
        DeliveryRepository deliveries = mock(DeliveryRepository.class);
        DeliveryStatusHistoryRepository history = mock(DeliveryStatusHistoryRepository.class);
        CarrierAssignmentPolicyRepository policies = mock(CarrierAssignmentPolicyRepository.class);
        CarrierZoneEligibilityRepository eligibility = mock(CarrierZoneEligibilityRepository.class);
        DeliveryZoneRepository zones = mock(DeliveryZoneRepository.class);
        CarrierWhatsAppDispatchRepository whatsapp = mock(CarrierWhatsAppDispatchRepository.class);
        OutboxEventRepository outbox = mock(OutboxEventRepository.class);
        AuditService audit = mock(AuditService.class);
        when(deliveries.findByOrderIdAndDeletedAtIsNull(orderId)).thenReturn(Optional.of(delivery));
        when(carriers.findAllByIkalCompanyIdAndOutletIdAndStatusAndDeletedAtIsNullOrderByDisplayNameAsc(
                companyId, outletId, CourierStatus.ACTIVE)).thenReturn(List.of(busier, lessBusy));
        when(deliveries.countByCourierIdAndStatusInAndDeletedAtIsNull(eq(busier.getId()), any()))
                .thenReturn(1L);
        when(deliveries.countByCourierIdAndStatusInAndDeletedAtIsNull(eq(lessBusy.getId()), any()))
                .thenReturn(0L);
        when(eligibility.findAllByCarrierIdIn(any())).thenReturn(List.of());
        when(zones.findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByNameEnAsc(
                companyId, outletId)).thenReturn(List.of(zone));
        CarrierAssignmentPolicy policy = new CarrierAssignmentPolicy(companyId, outletId);
        policy.update(true, CarrierAssignmentStrategy.LEAST_ACTIVE_THEN_PRIORITY, false, "en");
        when(policies.findByIkalCompanyIdAndOutletIdAndDeletedAtIsNull(companyId, outletId))
                .thenReturn(Optional.of(policy));

        CarrierAssignmentService service = new CarrierAssignmentService(carriers, deliveries,
                history, policies, eligibility, zones, whatsapp, outbox, audit,
                Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.autoAssign(order, actorId)).contains(lessBusy.getId());
        assertThat(delivery.getCourierId()).isEqualTo(lessBusy.getId());
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.ASSIGNED);
        assertThat(lessBusy.getLastAssignedAt()).isEqualTo(NOW);
        verify(carriers).save(lessBusy);
        verify(deliveries).save(delivery);
        verify(history).save(any());
    }

    @Test
    void activeLoadExcludesTerminalDeliveriesAndTheDeliveryBeingReleased() {
        UUID carrierId = UUID.randomUUID();
        UUID completedDeliveryId = UUID.randomUUID();
        DeliveryRepository deliveries = mock(DeliveryRepository.class);
        when(deliveries.countByCourierIdAndIdNotAndStatusInAndDeletedAtIsNull(
                eq(carrierId), eq(completedDeliveryId), any())).thenReturn(1L);

        CarrierAssignmentService service = new CarrierAssignmentService(
                mock(CourierRepository.class), deliveries,
                mock(DeliveryStatusHistoryRepository.class),
                mock(CarrierAssignmentPolicyRepository.class),
                mock(CarrierZoneEligibilityRepository.class),
                mock(DeliveryZoneRepository.class),
                mock(CarrierWhatsAppDispatchRepository.class),
                mock(OutboxEventRepository.class), mock(AuditService.class),
                Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.activeLoadExcluding(carrierId, completedDeliveryId)).isEqualTo(1L);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<DeliveryStatus>> statuses = ArgumentCaptor.forClass(Set.class);
        verify(deliveries).countByCourierIdAndIdNotAndStatusInAndDeletedAtIsNull(
                eq(carrierId), eq(completedDeliveryId), statuses.capture());
        assertThat(statuses.getValue()).containsExactlyInAnyOrder(
                DeliveryStatus.ASSIGNED,
                DeliveryStatus.PICKED_UP,
                DeliveryStatus.OUT_FOR_DELIVERY);
    }

    @Test
    void automaticAssignmentFailsClosedWhenAddressIsOutsideEveryActiveOutletZone()
            throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Courier carrier = carrier(companyId, outletId, "OUTSIDE", 1, 2);
        setId(carrier, UUID.randomUUID());
        Delivery delivery = new Delivery(companyId, orderId, outletId, null, null);
        setId(delivery, UUID.randomUUID());
        DeliveryZone zone = zone(companyId, outletId, UUID.randomUUID());
        Order order = order(companyId, outletId, orderId, "24.713600", "46.675300");

        CourierRepository carriers = mock(CourierRepository.class);
        DeliveryRepository deliveries = mock(DeliveryRepository.class);
        CarrierAssignmentPolicyRepository policies = mock(CarrierAssignmentPolicyRepository.class);
        CarrierZoneEligibilityRepository eligibility = mock(CarrierZoneEligibilityRepository.class);
        DeliveryZoneRepository zones = mock(DeliveryZoneRepository.class);
        when(deliveries.findByOrderIdAndDeletedAtIsNull(orderId)).thenReturn(Optional.of(delivery));
        when(carriers.findAllByIkalCompanyIdAndOutletIdAndStatusAndDeletedAtIsNullOrderByDisplayNameAsc(
                companyId, outletId, CourierStatus.ACTIVE)).thenReturn(List.of(carrier));
        when(deliveries.countByCourierIdAndStatusInAndDeletedAtIsNull(eq(carrier.getId()), any()))
                .thenReturn(0L);
        when(eligibility.findAllByCarrierIdIn(any())).thenReturn(List.of());
        when(zones.findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByNameEnAsc(
                companyId, outletId)).thenReturn(List.of(zone));
        CarrierAssignmentPolicy policy = new CarrierAssignmentPolicy(companyId, outletId);
        policy.update(true, CarrierAssignmentStrategy.LEAST_ACTIVE_THEN_PRIORITY, false, "en");
        when(policies.findByIkalCompanyIdAndOutletIdAndDeletedAtIsNull(companyId, outletId))
                .thenReturn(Optional.of(policy));

        CarrierAssignmentService service = service(carriers, deliveries, policies, eligibility, zones);

        assertThat(service.autoAssign(order, UUID.randomUUID())).isEmpty();
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.UNASSIGNED);
        assertThat(delivery.getCourierId()).isNull();
    }

    @Test
    void manualAssignmentRejectsCarrierWhoseConfiguredZonesDoNotCoverAddress()
            throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID carrierId = UUID.randomUUID();
        UUID coveringZoneId = UUID.randomUUID();
        Courier carrier = carrier(companyId, outletId, "RESTRICTED", 1, 2);
        setId(carrier, carrierId);
        Delivery delivery = new Delivery(companyId, orderId, outletId, coveringZoneId, null);
        setId(delivery, UUID.randomUUID());
        DeliveryZone coveringZone = zone(companyId, outletId, coveringZoneId);
        Order order = order(companyId, outletId, orderId, "18.216400", "42.505300");

        CarrierZoneEligibilityRepository eligibility = mock(CarrierZoneEligibilityRepository.class);
        DeliveryZoneRepository zones = mock(DeliveryZoneRepository.class);
        when(eligibility.findAllByCarrierIdIn(any())).thenReturn(List.of(
                new CarrierZoneEligibility(companyId, carrierId, UUID.randomUUID(),
                        UUID.randomUUID(), NOW)));
        when(zones.findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByNameEnAsc(
                companyId, outletId)).thenReturn(List.of(coveringZone));
        CarrierAssignmentService service = service(mock(CourierRepository.class),
                mock(DeliveryRepository.class), mock(CarrierAssignmentPolicyRepository.class),
                eligibility, zones);

        assertThatThrownBy(() -> service.assignManually(
                delivery, carrier, order, UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("carrier does not serve the delivery address");
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.UNASSIGNED);
        assertThat(delivery.getCourierId()).isNull();
    }

    @Test
    void manualAssignmentAllowsUnrestrictedCarrierInsideAnyActiveOutletZone()
            throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID zoneId = UUID.randomUUID();
        Courier carrier = carrier(companyId, outletId, "UNRESTRICTED", 1, 2);
        setId(carrier, UUID.randomUUID());
        Delivery delivery = new Delivery(companyId, orderId, outletId, zoneId, null);
        setId(delivery, UUID.randomUUID());
        Order order = order(companyId, outletId, orderId, "18.216400", "42.505300");
        CourierRepository carriers = mock(CourierRepository.class);
        DeliveryRepository deliveries = mock(DeliveryRepository.class);
        CarrierAssignmentPolicyRepository policies = mock(CarrierAssignmentPolicyRepository.class);
        CarrierZoneEligibilityRepository eligibility = mock(CarrierZoneEligibilityRepository.class);
        DeliveryZoneRepository zones = mock(DeliveryZoneRepository.class);
        when(eligibility.findAllByCarrierIdIn(any())).thenReturn(List.of());
        when(zones.findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByNameEnAsc(
                companyId, outletId)).thenReturn(List.of(zone(companyId, outletId, zoneId)));
        when(deliveries.countByCourierIdAndStatusInAndDeletedAtIsNull(eq(carrier.getId()), any()))
                .thenReturn(0L);
        when(policies.findByIkalCompanyIdAndOutletIdAndDeletedAtIsNull(companyId, outletId))
                .thenReturn(Optional.empty());
        CarrierAssignmentService service = service(carriers, deliveries, policies, eligibility, zones);

        service.assignManually(delivery, carrier, order, UUID.randomUUID());

        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.ASSIGNED);
        assertThat(delivery.getCourierId()).isEqualTo(carrier.getId());
    }

    private static Courier carrier(UUID companyId, UUID outletId, String code,
            int priority, int capacity) {
        return new Courier(companyId, outletId, null, null, code, code,
                "+9665" + String.format("%08d", Math.abs(code.hashCode()) % 100_000_000),
                CarrierVehicleType.MOTORCYCLE, null, null, true, priority, capacity);
    }

    private static DeliveryZone zone(UUID companyId, UUID outletId, UUID zoneId)
            throws Exception {
        DeliveryZone zone = new DeliveryZone(
                companyId, outletId, "ABHA", "Abha", "أبها");
        zone.configure(DeliveryGeometryType.RADIUS,
                new BigDecimal("18.216400"), new BigDecimal("42.505300"),
                new BigDecimal("5"), null, BigDecimal.ZERO, BigDecimal.ZERO,
                25, "SAR", DeliveryZoneStatus.ACTIVE);
        setId(zone, zoneId);
        return zone;
    }

    private static Order order(UUID companyId, UUID outletId, UUID orderId,
            String latitude, String longitude) {
        Order order = mock(Order.class);
        when(order.getId()).thenReturn(orderId);
        when(order.getIkalCompanyId()).thenReturn(companyId);
        when(order.getOutletId()).thenReturn(outletId);
        when(order.getDeliveryLatitude()).thenReturn(new BigDecimal(latitude));
        when(order.getDeliveryLongitude()).thenReturn(new BigDecimal(longitude));
        return order;
    }

    private static CarrierAssignmentService service(CourierRepository carriers,
            DeliveryRepository deliveries, CarrierAssignmentPolicyRepository policies,
            CarrierZoneEligibilityRepository eligibility, DeliveryZoneRepository zones) {
        return new CarrierAssignmentService(carriers, deliveries,
                mock(DeliveryStatusHistoryRepository.class), policies, eligibility, zones,
                mock(CarrierWhatsAppDispatchRepository.class),
                mock(OutboxEventRepository.class), mock(AuditService.class),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
