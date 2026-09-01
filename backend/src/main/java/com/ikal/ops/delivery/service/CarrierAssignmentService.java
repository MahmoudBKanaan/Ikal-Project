package com.ikal.ops.delivery.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.delivery.domain.CarrierAssignmentPolicy;
import com.ikal.ops.delivery.domain.CarrierAssignmentStrategy;
import com.ikal.ops.delivery.domain.CarrierWhatsAppDispatch;
import com.ikal.ops.delivery.domain.CarrierWhatsAppDispatchStatus;
import com.ikal.ops.delivery.domain.CarrierZoneEligibility;
import com.ikal.ops.delivery.domain.Courier;
import com.ikal.ops.delivery.domain.CourierStatus;
import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.domain.DeliveryStatusHistory;
import com.ikal.ops.delivery.domain.DeliveryZone;
import com.ikal.ops.delivery.domain.DeliveryZoneCoverage;
import com.ikal.ops.delivery.repository.CarrierAssignmentPolicyRepository;
import com.ikal.ops.delivery.repository.CarrierWhatsAppDispatchRepository;
import com.ikal.ops.delivery.repository.CarrierZoneEligibilityRepository;
import com.ikal.ops.delivery.repository.CourierRepository;
import com.ikal.ops.delivery.repository.DeliveryRepository;
import com.ikal.ops.delivery.repository.DeliveryStatusHistoryRepository;
import com.ikal.ops.delivery.repository.DeliveryZoneRepository;
import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.order.domain.Order;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CarrierAssignmentService {
    private static final Set<DeliveryStatus> ACTIVE_DELIVERY_STATUSES = Set.of(
            DeliveryStatus.ASSIGNED, DeliveryStatus.PICKED_UP, DeliveryStatus.OUT_FOR_DELIVERY);
    private static final Set<CarrierWhatsAppDispatchStatus> OPEN_DISPATCH_STATUSES = Set.of(
            CarrierWhatsAppDispatchStatus.PENDING, CarrierWhatsAppDispatchStatus.FAILED);

    private final CourierRepository carriers;
    private final DeliveryRepository deliveries;
    private final DeliveryStatusHistoryRepository history;
    private final CarrierAssignmentPolicyRepository policies;
    private final CarrierZoneEligibilityRepository eligibility;
    private final DeliveryZoneRepository zones;
    private final CarrierWhatsAppDispatchRepository whatsappDispatches;
    private final OutboxEventRepository outbox;
    private final AuditService audit;
    private final Clock clock;

    public CarrierAssignmentService(CourierRepository carriers, DeliveryRepository deliveries,
            DeliveryStatusHistoryRepository history, CarrierAssignmentPolicyRepository policies,
            CarrierZoneEligibilityRepository eligibility,
            DeliveryZoneRepository zones,
            CarrierWhatsAppDispatchRepository whatsappDispatches,
            OutboxEventRepository outbox, AuditService audit, Clock clock) {
        this.carriers = carriers;
        this.deliveries = deliveries;
        this.history = history;
        this.policies = policies;
        this.eligibility = eligibility;
        this.zones = zones;
        this.whatsappDispatches = whatsappDispatches;
        this.outbox = outbox;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Optional<UUID> autoAssign(Order order, UUID actorId) {
        Objects.requireNonNull(order, "order is required");
        Delivery delivery = deliveries.findByOrderIdAndDeletedAtIsNull(order.getId()).orElse(null);
        if (delivery == null || delivery.getStatus() != DeliveryStatus.UNASSIGNED) {
            return Optional.empty();
        }
        CarrierAssignmentPolicy policy = policy(order.getIkalCompanyId(), order.getOutletId());
        if (!policy.isAutoAssignmentEnabled()) return Optional.empty();
        List<DeliveryZone> coveringZones = coveringZones(order);
        if (coveringZones.isEmpty()) return Optional.empty();

        List<Courier> candidates = carriers
                .findAllByIkalCompanyIdAndOutletIdAndStatusAndDeletedAtIsNullOrderByDisplayNameAsc(
                        order.getIkalCompanyId(), order.getOutletId(), CourierStatus.ACTIVE);
        Map<UUID, Long> loads = activeLoads(candidates);
        Map<UUID, Set<UUID>> eligibleZones = eligibleZones(candidates);
        Comparator<Courier> comparator = comparator(policy.getSelectionStrategy(), loads);
        Courier selected = candidates.stream()
                .filter(candidate -> candidate.canAcceptAutomaticAssignment(
                        loads.getOrDefault(candidate.getId(), 0L).intValue()))
                .filter(candidate -> acceptsAddress(candidate.getId(), coveringZones, eligibleZones))
                .min(comparator)
                .orElse(null);
        if (selected == null) return Optional.empty();
        assign(delivery, selected, order, policy, actorId, true);
        return Optional.of(selected.getId());
    }

    @Transactional
    public void assignManually(Delivery delivery, Courier carrier, Order order, UUID actorId) {
        Objects.requireNonNull(delivery, "delivery is required");
        Objects.requireNonNull(carrier, "carrier is required");
        Objects.requireNonNull(order, "order is required");
        if (!acceptsAddress(carrier.getId(), coveringZones(order),
                eligibleZones(List.of(carrier)))) {
            throw new IllegalStateException("carrier does not serve the delivery address");
        }
        long load = activeLoad(carrier.getId());
        if (delivery.getCourierId() != null && delivery.getCourierId().equals(carrier.getId())) return;
        if (!carrier.canAcceptManualAssignment(Math.toIntExact(load))) {
            throw new IllegalStateException("carrier is unavailable or at capacity");
        }
        assign(delivery, carrier, order,
                policy(delivery.getIkalCompanyId(), delivery.getOutletId()), actorId, false);
    }

    public long activeLoad(UUID carrierId) {
        return deliveries.countByCourierIdAndStatusInAndDeletedAtIsNull(
                carrierId, ACTIVE_DELIVERY_STATUSES);
    }

    public long activeLoadExcluding(UUID carrierId, UUID deliveryId) {
        return deliveries.countByCourierIdAndIdNotAndStatusInAndDeletedAtIsNull(
                carrierId, deliveryId, ACTIVE_DELIVERY_STATUSES);
    }

    private void assign(Delivery delivery, Courier carrier, Order order,
            CarrierAssignmentPolicy policy, UUID actorId, boolean automatic) {
        if (!delivery.getOutletId().equals(carrier.getOutletId())) {
            throw new IllegalArgumentException("carrier and delivery must belong to the same outlet");
        }
        Instant now = clock.instant();
        UUID previousCarrierId = delivery.getCourierId();
        if (previousCarrierId != null && !previousCarrierId.equals(carrier.getId())) {
            carriers.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                    previousCarrierId, delivery.getIkalCompanyId()).ifPresent(previous -> {
                        long remaining = Math.max(0, activeLoad(previous.getId()) - 1);
                        previous.release(Math.toIntExact(remaining));
                        previous.markUpdated(actorId);
                        carriers.save(previous);
                    });
            whatsappDispatches.findAllByDeliveryIdAndStatusIn(
                    delivery.getId(), OPEN_DISPATCH_STATUSES).forEach(value -> {
                        value.cancel(now, actorId);
                        whatsappDispatches.save(value);
                    });
        }
        long carrierLoadBeforeAssignment = activeLoad(carrier.getId());
        DeliveryStatus previousStatus = delivery.assign(carrier.getId());
        long newLoad = carrierLoadBeforeAssignment + 1;
        carrier.recordAssignment(Math.toIntExact(newLoad), now);
        carrier.markUpdated(actorId);
        delivery.markUpdated(actorId);
        carriers.save(carrier);
        deliveries.save(delivery);
        history.save(new DeliveryStatusHistory(delivery.getId(), previousStatus,
                delivery.getStatus(), actorId,
                automatic ? "AUTO_ASSIGNED"
                        : previousCarrierId == null ? "MANUALLY_ASSIGNED" : "MANUALLY_REASSIGNED",
                null, null, now));
        audit.record(AuditCommand.of(delivery.getIkalCompanyId(), null, actorId,
                automatic ? "delivery.carrier.auto_assigned"
                        : previousCarrierId == null
                                ? "delivery.carrier.assigned"
                                : "delivery.carrier.reassigned",
                "DELIVERY", delivery.getId()).withDetails(
                        "{\"carrierId\":\"" + carrier.getId() + "\"}"));
        if (policy.isWhatsappEnabled()) queueWhatsApp(delivery, carrier, order, policy, actorId, now);
    }

    private void queueWhatsApp(Delivery delivery, Courier carrier, Order order,
            CarrierAssignmentPolicy policy, UUID actorId, Instant now) {
        CarrierWhatsAppDispatch dispatch = new CarrierWhatsAppDispatch(
                delivery.getIkalCompanyId(), delivery.getId(), carrier.getId(),
                carrier.getWhatsappNumber(), policy.getMessageLocale(),
                message(order, policy.getMessageLocale()), now);
        dispatch.markCreated(actorId);
        whatsappDispatches.saveAndFlush(dispatch);
        outbox.save(new OutboxEvent("Delivery", delivery.getId(),
                "Delivery.CarrierWhatsAppRequested",
                "{\"dispatchId\":\"" + dispatch.getId() + "\",\"carrierId\":\""
                        + carrier.getId() + "\"}"));
    }

    private CarrierAssignmentPolicy policy(UUID companyId, UUID outletId) {
        return policies.findByIkalCompanyIdAndOutletIdAndDeletedAtIsNull(companyId, outletId)
                .orElseGet(() -> new CarrierAssignmentPolicy(companyId, outletId));
    }

    private Map<UUID, Long> activeLoads(Collection<Courier> values) {
        Map<UUID, Long> result = new HashMap<>();
        values.forEach(value -> result.put(value.getId(), activeLoad(value.getId())));
        return result;
    }

    private Map<UUID, Set<UUID>> eligibleZones(Collection<Courier> values) {
        Map<UUID, Set<UUID>> result = new HashMap<>();
        if (values.isEmpty()) return result;
        eligibility.findAllByCarrierIdIn(values.stream().map(Courier::getId).toList())
                .forEach(value -> result.computeIfAbsent(value.getCarrierId(), ignored -> new HashSet<>())
                        .add(value.getZoneId()));
        return result;
    }

    private List<DeliveryZone> coveringZones(Order order) {
        return zones.findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByNameEnAsc(
                        order.getIkalCompanyId(), order.getOutletId()).stream()
                .filter(zone -> DeliveryZoneCoverage.covers(
                        zone, order.getDeliveryLatitude(), order.getDeliveryLongitude()))
                .toList();
    }

    private static boolean acceptsAddress(UUID carrierId, List<DeliveryZone> coveringZones,
            Map<UUID, Set<UUID>> eligibleZones) {
        if (coveringZones.isEmpty()) return false;
        Set<UUID> restricted = eligibleZones.getOrDefault(carrierId, Set.of());
        return restricted.isEmpty()
                || coveringZones.stream().map(DeliveryZone::getId).anyMatch(restricted::contains);
    }

    private static Comparator<Courier> comparator(CarrierAssignmentStrategy strategy,
            Map<UUID, Long> loads) {
        Comparator<Courier> load = Comparator.comparingLong(
                value -> loads.getOrDefault(value.getId(), 0L));
        Comparator<Courier> priority = Comparator.comparingInt(Courier::getAssignmentPriority);
        Comparator<Courier> fairness = Comparator.comparing(
                Courier::getLastAssignedAt,
                Comparator.nullsFirst(Comparator.naturalOrder()));
        Comparator<Courier> stable = Comparator.comparing(Courier::getId);
        return strategy == CarrierAssignmentStrategy.PRIORITY_THEN_LEAST_ACTIVE
                ? priority.thenComparing(load).thenComparing(fairness).thenComparing(stable)
                : load.thenComparing(priority).thenComparing(fairness).thenComparing(stable);
    }

    private static String message(Order order, String locale) {
        String orderNumber = order.getOrderNumber() == null ? order.getId().toString() : order.getOrderNumber();
        String city = "ar".equals(locale) && order.getDeliveryCityNameAr() != null
                ? order.getDeliveryCityNameAr() : order.getDeliveryCity();
        String district = "ar".equals(locale) && order.getDeliveryDistrictNameAr() != null
                ? order.getDeliveryDistrictNameAr() : order.getDeliveryDistrict();
        String address = Stream.of(city, district, order.getDeliveryAddressLine())
                .filter(value -> value != null && !value.isBlank()).reduce((a, b) -> a + ", " + b)
                .orElse("-");
        String map = order.getDeliveryLatitude() == null || order.getDeliveryLongitude() == null
                ? "-" : "https://maps.google.com/?q=" + order.getDeliveryLatitude().toPlainString()
                        + "," + order.getDeliveryLongitude().toPlainString();
        String value = "ar".equals(locale)
                ? "تم إسناد طلب التوصيل " + orderNumber + " إليك. العنوان: " + address
                        + ". الموقع: " + map
                : "Delivery order " + orderNumber + " has been assigned to you. Address: "
                        + address + ". Location: " + map;
        return value.length() <= 4096 ? value : value.substring(0, 4096);
    }
}
