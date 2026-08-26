package com.ikal.ops.delivery.service;

import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.domain.DeliveryStatusHistory;
import com.ikal.ops.delivery.domain.DeliveryZone;
import com.ikal.ops.delivery.domain.DeliveryZoneCoverage;
import com.ikal.ops.delivery.domain.DeliveryZoneStatus;
import com.ikal.ops.delivery.repository.DeliveryRepository;
import com.ikal.ops.delivery.repository.DeliveryStatusHistoryRepository;
import com.ikal.ops.delivery.repository.DeliveryZoneRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryProvisioningService {
    private final DeliveryRepository deliveries;
    private final DeliveryZoneRepository zones;
    private final DeliveryStatusHistoryRepository history;
    private final Clock clock;
    public DeliveryProvisioningService(DeliveryRepository deliveries, DeliveryZoneRepository zones,
            DeliveryStatusHistoryRepository history, Clock clock) {
        this.deliveries = deliveries; this.zones = zones; this.history = history; this.clock = clock;
    }
    @Transactional
    public void provision(Order order, UUID actorUserId) {
        Objects.requireNonNull(order, "order is required");
        if ((order.getOrderType() != OrderType.DELIVERY
                && order.getOrderType() != OrderType.PLATFORM_DELIVERY)
                || deliveries.existsByOrderId(order.getId())) return;
        List<DeliveryZone> activeZones = zones
                .findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByNameEnAsc(
                        order.getIkalCompanyId(), order.getOutletId())
                .stream()
                .filter(candidate -> candidate.getStatus() == DeliveryZoneStatus.ACTIVE)
                .toList();
        DeliveryZone zone = DeliveryZoneCoverage.selectCoveringZone(
                activeZones, order.getDeliveryLatitude(), order.getDeliveryLongitude());
        Instant estimate = zone == null ? null : clock.instant().plus(zone.getEstimatedMinutes(), ChronoUnit.MINUTES);
        Delivery delivery = new Delivery(order.getIkalCompanyId(), order.getId(), order.getOutletId(),
                zone == null ? null : zone.getId(), estimate);
        delivery.markCreated(actorUserId); deliveries.saveAndFlush(delivery);
        history.save(new DeliveryStatusHistory(delivery.getId(), null, DeliveryStatus.UNASSIGNED,
                actorUserId, null, null, null, clock.instant()));
    }
}
