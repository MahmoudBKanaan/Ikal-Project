package com.ikal.ops.delivery.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.delivery.domain.Courier;
import com.ikal.ops.delivery.domain.CarrierAssignmentPolicy;
import com.ikal.ops.delivery.domain.CarrierZoneEligibility;
import com.ikal.ops.delivery.domain.CourierAvailability;
import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.domain.DeliveryCommandReceipt;
import com.ikal.ops.delivery.domain.DeliveryLocationUpdate;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.domain.DeliveryStatusHistory;
import com.ikal.ops.delivery.domain.DeliveryZone;
import com.ikal.ops.delivery.domain.DeliveryZoneStatus;
import com.ikal.ops.delivery.dto.AssignCourierRequest;
import com.ikal.ops.delivery.dto.CourierCreateRequest;
import com.ikal.ops.delivery.dto.CourierResponse;
import com.ikal.ops.delivery.dto.CourierUpdateRequest;
import com.ikal.ops.delivery.dto.CarrierAssignmentPolicyRequest;
import com.ikal.ops.delivery.dto.CarrierAssignmentPolicyResponse;
import com.ikal.ops.delivery.dto.DeliveryAction;
import com.ikal.ops.delivery.dto.DeliveryDetail;
import com.ikal.ops.delivery.dto.DeliveryFailureRequest;
import com.ikal.ops.delivery.dto.DeliveryHistoryResponse;
import com.ikal.ops.delivery.dto.DeliveryLocationRequest;
import com.ikal.ops.delivery.dto.DeliverySummary;
import com.ikal.ops.delivery.dto.DeliveryZoneRequest;
import com.ikal.ops.delivery.dto.DeliveryZoneResponse;
import com.ikal.ops.delivery.repository.CourierRepository;
import com.ikal.ops.delivery.repository.CarrierAssignmentPolicyRepository;
import com.ikal.ops.delivery.repository.CarrierZoneEligibilityRepository;
import com.ikal.ops.delivery.repository.DeliveryCommandReceiptRepository;
import com.ikal.ops.delivery.repository.DeliveryLocationUpdateRepository;
import com.ikal.ops.delivery.repository.DeliveryRepository;
import com.ikal.ops.delivery.repository.DeliveryStatusHistoryRepository;
import com.ikal.ops.delivery.repository.DeliveryZoneRepository;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.repository.AppUserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultDeliveryManagementService implements DeliveryManagementService {
    private static final String READ = "delivery.read";
    private static final String MANAGE = "delivery.manage";
    private final DeliveryZoneRepository zones;
    private final CourierRepository couriers;
    private final CarrierAssignmentPolicyRepository carrierPolicies;
    private final CarrierZoneEligibilityRepository carrierZones;
    private final CarrierZoneEligibilitySynchronizer carrierZoneSynchronizer;
    private final CarrierAssignmentService carrierAssignments;
    private final DeliveryRepository deliveries;
    private final DeliveryStatusHistoryRepository history;
    private final DeliveryLocationUpdateRepository locations;
    private final DeliveryCommandReceiptRepository receipts;
    private final OrderRepository orders;
    private final OutletRepository outlets;
    private final EmployeeRepository employees;
    private final AppUserRepository appUsers;
    private final PermissionService permissions;
    private final AuditService audits;
    private final Clock clock;

    public DefaultDeliveryManagementService(DeliveryZoneRepository zones, CourierRepository couriers,
            CarrierAssignmentPolicyRepository carrierPolicies,
            CarrierZoneEligibilityRepository carrierZones,
            CarrierZoneEligibilitySynchronizer carrierZoneSynchronizer,
            CarrierAssignmentService carrierAssignments,
            DeliveryRepository deliveries, DeliveryStatusHistoryRepository history,
            DeliveryLocationUpdateRepository locations, DeliveryCommandReceiptRepository receipts,
            OrderRepository orders, OutletRepository outlets, EmployeeRepository employees,
            AppUserRepository appUsers, PermissionService permissions, AuditService audits, Clock clock) {
        this.zones = zones; this.couriers = couriers; this.carrierPolicies = carrierPolicies;
        this.carrierZones = carrierZones; this.carrierZoneSynchronizer = carrierZoneSynchronizer;
        this.carrierAssignments = carrierAssignments;
        this.deliveries = deliveries; this.history = history;
        this.locations = locations; this.receipts = receipts; this.orders = orders; this.outlets = outlets;
        this.employees = employees; this.appUsers = appUsers; this.permissions = permissions;
        this.audits = audits; this.clock = clock;
    }

    @Override @Transactional(readOnly = true)
    public List<DeliveryZoneResponse> searchZones(UUID outletId, DeliveryZoneStatus status, CurrentUser user) {
        authorizeSearch(outletId, user);
        List<DeliveryZone> found = outletId != null
                ? zones.findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByNameEnAsc(user.ikalCompanyId(), outletId)
                : status != null
                        ? zones.findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(user.ikalCompanyId(), status)
                        : zones.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEnAsc(user.ikalCompanyId());
        return found.stream().filter(zone -> status == null || zone.getStatus() == status)
                .filter(zone -> visibleOutlet(zone.getOutletId(), user)).map(DeliveryZoneResponse::from).toList();
    }

    @Override @Transactional
    public DeliveryZoneResponse createZone(DeliveryZoneRequest request, String key, CurrentUser user) {
        authorizeOutlet(request.outletId(), user, MANAGE); requireOutlet(request.outletId(), user);
        String fingerprint = fingerprint("create-zone", request);
        UUID replay = replay(user, key, "create-zone", fingerprint);
        if (replay != null) return DeliveryZoneResponse.from(loadZone(replay, user));
        DeliveryZone zone = new DeliveryZone(user.ikalCompanyId(), request.outletId(), request.code(), request.nameEn(), request.nameAr());
        configure(zone, request); zone.markCreated(user.userId()); zones.saveAndFlush(zone);
        receipt(user, key, "create-zone", fingerprint, zone.getId()); audit("delivery.zone.created", "DELIVERY_ZONE", zone.getId(), null, user);
        return DeliveryZoneResponse.from(zone);
    }

    @Override @Transactional
    public DeliveryZoneResponse updateZone(UUID id, DeliveryZoneRequest request, String key, CurrentUser user) {
        DeliveryZone zone = loadZone(id, user); authorizeOutlet(zone.getOutletId(), user, MANAGE);
        if (!zone.getOutletId().equals(request.outletId()) || !zone.getCode().equalsIgnoreCase(request.code())) throw new IllegalArgumentException("zone outletId and code are immutable");
        String fingerprint = fingerprint("update-zone:" + id, request); UUID replay = replay(user, key, "update-zone", fingerprint);
        if (replay != null) return DeliveryZoneResponse.from(loadZone(replay, user));
        zone.rename(request.nameEn(), request.nameAr()); configure(zone, request); zone.markUpdated(user.userId()); zones.save(zone);
        receipt(user, key, "update-zone", fingerprint, id); audit("delivery.zone.updated", "DELIVERY_ZONE", id, null, user);
        return DeliveryZoneResponse.from(zone);
    }

    @Override @Transactional(readOnly = true)
    public List<CourierResponse> searchCouriers(UUID outletId, CourierAvailability availability, CurrentUser user) {
        authorizeSearch(outletId, user);
        List<Courier> found = outletId != null
                ? couriers.findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByDisplayNameAsc(user.ikalCompanyId(), outletId)
                : availability != null
                        ? couriers.findAllByIkalCompanyIdAndAvailabilityAndDeletedAtIsNullOrderByDisplayNameAsc(user.ikalCompanyId(), availability)
                        : couriers.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByDisplayNameAsc(user.ikalCompanyId());
        return found.stream().filter(c -> availability == null || c.getAvailability() == availability)
                .filter(c -> visibleOutlet(c.getOutletId(), user)).map(this::carrierResponse).toList();
    }

    @Override @Transactional
    public CourierResponse createCourier(CourierCreateRequest request, String key, CurrentUser user) {
        authorizeOutlet(request.outletId(), user, MANAGE); requireOutlet(request.outletId(), user);
        if (request.employeeId() != null && employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(request.employeeId(), user.ikalCompanyId()).isEmpty()) throw unavailable("employee");
        if (request.userId() != null && appUsers.findAccessibleById(request.userId(), user.ikalCompanyId()).isEmpty()) throw unavailable("user");
        String fingerprint = fingerprint("create-courier", request); UUID replay = replay(user, key, "create-courier", fingerprint);
        if (replay != null) return carrierResponse(loadCourier(replay, user));
        Courier courier = new Courier(user.ikalCompanyId(), request.outletId(), request.employeeId(),
                request.userId(), request.code(), request.displayName(), request.whatsappNumber(),
                request.vehicleType(), request.vehicleRegistration(), request.notes(),
                request.autoAssignmentEnabled(), request.assignmentPriority(),
                request.maxActiveDeliveries());
        courier.markCreated(user.userId()); couriers.saveAndFlush(courier);
        replaceEligibleZones(courier, request.eligibleZoneIds(), user);
        receipt(user, key, "create-courier", fingerprint, courier.getId()); audit("delivery.courier.created", "COURIER", courier.getId(), null, user);
        return carrierResponse(courier);
    }

    @Override @Transactional
    public CourierResponse updateCourier(UUID id, CourierUpdateRequest request, String key, CurrentUser user) {
        Courier courier = loadCourier(id, user); authorizeOutlet(courier.getOutletId(), user, MANAGE);
        authorizeOutlet(request.outletId(), user, MANAGE); requireOutlet(request.outletId(), user);
        String fingerprint = fingerprint("update-courier:" + id, request); UUID replay = replay(user, key, "update-courier", fingerprint);
        if (replay != null) return carrierResponse(loadCourier(replay, user));
        requireVersion(courier, request.version());
        long active = carrierAssignments.activeLoad(courier.getId());
        if (active > 0 && !courier.getOutletId().equals(request.outletId())) {
            throw new IllegalStateException(
                    "a carrier with active deliveries cannot be moved to another outlet");
        }
        courier.update(request.outletId(), request.displayName(), request.whatsappNumber(),
                request.vehicleType(), request.vehicleRegistration(), request.notes(),
                request.autoAssignmentEnabled(), request.assignmentPriority(),
                request.maxActiveDeliveries(), request.status(), request.availability(),
                Math.toIntExact(active));
        courier.markUpdated(user.userId()); couriers.save(courier);
        replaceEligibleZones(courier, request.eligibleZoneIds(), user);
        receipt(user, key, "update-courier", fingerprint, id); audit("delivery.courier.updated", "COURIER", id, null, user);
        return carrierResponse(courier);
    }

    @Override @Transactional
    public CourierResponse deleteCourier(UUID id, long version, String key, CurrentUser user) {
        String fingerprint = fingerprint("delete-courier:" + id, version);
        UUID replay = replay(user, key, "delete-courier", fingerprint);
        if (replay != null) {
            Courier deleted = couriers.findById(replay)
                    .filter(value -> value.belongsToIkalCompany(user.ikalCompanyId()))
                    .orElseThrow(() -> unavailable("carrier"));
            authorizeOutlet(deleted.getOutletId(), user, MANAGE);
            return carrierResponseIncludingDeleted(deleted);
        }
        Courier courier = loadCourier(id, user); authorizeOutlet(courier.getOutletId(), user, MANAGE);
        requireVersion(courier, version);
        if (carrierAssignments.activeLoad(id) > 0) {
            throw new IllegalStateException("a carrier with active deliveries cannot be deleted");
        }
        CourierResponse response = carrierResponse(courier);
        carrierZones.deleteAllByCarrierId(id);
        courier.markDeleted(user.userId()); couriers.save(courier);
        receipt(user, key, "delete-courier", fingerprint, id);
        audit("delivery.carrier.deleted", "CARRIER", id, null, user);
        return response;
    }

    @Override @Transactional(readOnly = true)
    public CarrierAssignmentPolicyResponse getCarrierAssignmentPolicy(UUID outletId,
            CurrentUser user) {
        authorizeOutletRead(outletId, user); requireOutlet(outletId, user);
        return CarrierAssignmentPolicyResponse.from(carrierPolicies
                .findByIkalCompanyIdAndOutletIdAndDeletedAtIsNull(user.ikalCompanyId(), outletId)
                .orElseGet(() -> new CarrierAssignmentPolicy(user.ikalCompanyId(), outletId)));
    }

    @Override @Transactional
    public CarrierAssignmentPolicyResponse updateCarrierAssignmentPolicy(
            CarrierAssignmentPolicyRequest request, String key, CurrentUser user) {
        authorizeOutlet(request.outletId(), user, MANAGE); requireOutlet(request.outletId(), user);
        String fingerprint = fingerprint("carrier-assignment-policy:" + request.outletId(), request);
        UUID replay = replay(user, key, "carrier-assignment-policy", fingerprint);
        if (replay != null) return getCarrierAssignmentPolicy(request.outletId(), user);
        CarrierAssignmentPolicy policy = carrierPolicies
                .findByIkalCompanyIdAndOutletIdAndDeletedAtIsNull(
                        user.ikalCompanyId(), request.outletId())
                .orElseGet(() -> {
                    CarrierAssignmentPolicy created = new CarrierAssignmentPolicy(
                            user.ikalCompanyId(), request.outletId());
                    created.markCreated(user.userId());
                    return created;
                });
        if (policy.getId() != null && request.version() != null) requireVersion(policy, request.version());
        policy.update(request.autoAssignmentEnabled(), request.selectionStrategy(),
                request.whatsappEnabled(), request.messageLocale());
        policy.markUpdated(user.userId()); carrierPolicies.saveAndFlush(policy);
        receipt(user, key, "carrier-assignment-policy", fingerprint, policy.getId());
        audit("delivery.carrier.assignment_policy.updated", "CARRIER_ASSIGNMENT_POLICY",
                policy.getId(), null, user);
        return CarrierAssignmentPolicyResponse.from(policy);
    }

    @Override @Transactional(readOnly = true)
    public List<DeliverySummary> searchDeliveries(UUID outletId, DeliveryStatus status, CurrentUser user) {
        authorizeSearch(outletId, user);
        List<Delivery> found = outletId != null
                ? deliveries.findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByCreatedAtDesc(user.ikalCompanyId(), outletId)
                : status != null ? deliveries.findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(user.ikalCompanyId(), status)
                : deliveries.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(user.ikalCompanyId());
        List<Delivery> visible = found.stream().filter(d -> (status == null || d.getStatus() == status) && visibleOutlet(d.getOutletId(), user)).toList();
        Map<UUID, Order> orderMap = orders.findAllByIdInAndIkalCompanyIdAndDeletedAtIsNull(visible.stream().map(Delivery::getOrderId).toList(), user.ikalCompanyId()).stream().collect(Collectors.toMap(Order::getId, Function.identity()));
        return visible.stream().map(d -> summary(d, requireOrder(orderMap.get(d.getOrderId())))).toList();
    }

    @Override @Transactional(readOnly = true)
    public DeliveryDetail getDelivery(UUID id, CurrentUser user) { Delivery delivery = loadDelivery(id, user); authorizeOutletRead(delivery.getOutletId(), user); return detail(delivery, loadOrder(delivery, user)); }

    @Override @Transactional
    public DeliveryDetail assign(UUID id, AssignCourierRequest request, String key, CurrentUser user) {
        Delivery delivery = mutable(id, user); String fp = fingerprint("assign:" + id, request); UUID replay = replay(user, key, "assign", fp); if (replay != null) { Delivery replayed = loadDelivery(replay, user); return detail(replayed, loadOrder(replayed, user)); }
        Courier courier = loadCourier(request.courierId(), user); authorizeOutlet(courier.getOutletId(), user, MANAGE);
        if (!delivery.getOutletId().equals(courier.getOutletId())) throw new IllegalArgumentException("courier and delivery must belong to the same outlet");
        UUID previousCourierId = delivery.getCourierId();
        if (delivery.getStatus() == DeliveryStatus.ASSIGNED && courier.getId().equals(previousCourierId)) {
            receipt(user, key, "assign", fp, id);
            return detail(delivery, loadOrder(delivery, user));
        }
        Order order = loadOrder(delivery, user);
        carrierAssignments.assignManually(delivery, courier, order, user.userId());
        receipt(user, key, "assign", fp, id); return detail(delivery, order);
    }

    @Override @Transactional public DeliveryDetail pickedUp(UUID id, String key, CurrentUser user) { return transition(id, "picked-up", key, null, user); }
    @Override @Transactional public DeliveryDetail outForDelivery(UUID id, String key, CurrentUser user) { return transition(id, "out-for-delivery", key, null, user); }
    @Override @Transactional public DeliveryDetail delivered(UUID id, String key, CurrentUser user) { return transition(id, "delivered", key, null, user); }
    @Override @Transactional public DeliveryDetail failed(UUID id, DeliveryFailureRequest request, String key, CurrentUser user) { return transition(id, "failed", key, request.reason(), user); }

    @Override @Transactional
    public DeliveryDetail updateLocation(UUID id, DeliveryLocationRequest request, String key, CurrentUser user) {
        Delivery delivery = mutable(id, user); String fp = fingerprint("location:" + id, request); UUID replay = replay(user, key, "location", fp); if (replay != null) { Delivery replayed = loadDelivery(replay, user); return detail(replayed, loadOrder(replayed, user)); }
        Instant now = clock.instant(); if (request.recordedAt().isAfter(now.plusSeconds(300))) throw new IllegalArgumentException("recordedAt cannot be in the future");
        delivery.updateLocation(request.latitude(), request.longitude(), request.recordedAt()); delivery.markUpdated(user.userId()); deliveries.save(delivery);
        locations.save(new DeliveryLocationUpdate(id, delivery.getCourierId(), request.latitude(), request.longitude(), request.recordedAt(), now, user.userId()));
        receipt(user, key, "location", fp, id); audit("delivery.location.updated", "DELIVERY", id, null, user);
        return detail(delivery, loadOrder(delivery, user));
    }

    private DeliveryDetail transition(UUID id, String operation, String key, String reason, CurrentUser user) {
        Delivery delivery = mutable(id, user); String fp = fingerprint(operation + ":" + id, reason); UUID replay = replay(user, key, operation, fp); if (replay != null) { Delivery replayed = loadDelivery(replay, user); return detail(replayed, loadOrder(replayed, user)); }
        Instant now = clock.instant(); DeliveryStatus previous; Order order = loadOrder(delivery, user);
        switch (operation) {
            case "picked-up" -> {
                requireOrderStatus(order, operation, OrderStatus.READY);
                previous = delivery.markPickedUp(now);
            }
            case "out-for-delivery" -> {
                requireOrderStatus(order, operation, OrderStatus.READY,
                        OrderStatus.OUT_FOR_DELIVERY, OrderStatus.COMPLETED);
                previous = delivery.markOutForDelivery(now);
                if (order.getStatus() == OrderStatus.READY) {
                    order.markOutForDelivery();
                    orders.save(order);
                }
            }
            case "delivered" -> {
                requireOrderStatus(order, operation,
                        OrderStatus.OUT_FOR_DELIVERY, OrderStatus.COMPLETED);
                previous = delivery.markDelivered(now);
                if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
                    order.complete();
                    orders.save(order);
                }
                releaseCourier(delivery, user);
            }
            case "failed" -> { previous = delivery.markFailed(now, reason); releaseCourier(delivery, user); }
            default -> throw new IllegalArgumentException("unknown delivery transition");
        }
        persistTransition(delivery, previous, reason, user); receipt(user, key, operation, fp, id); return detail(delivery, order);
    }

    private void persistTransition(Delivery delivery, DeliveryStatus previous, String reason, CurrentUser user) {
        delivery.markUpdated(user.userId()); deliveries.save(delivery);
        history.save(new DeliveryStatusHistory(delivery.getId(), previous, delivery.getStatus(), user.userId(), reason, delivery.getLatestLatitude(), delivery.getLatestLongitude(), clock.instant()));
        audit("delivery.status.changed", "DELIVERY", delivery.getId(), previous + "->" + delivery.getStatus(), user);
    }
    private static void requireOrderStatus(Order order, String operation, OrderStatus... allowed) {
        for (OrderStatus status : allowed) {
            if (order.getStatus() == status) return;
        }
        throw new IllegalStateException("cannot mark delivery " + operation
                + " while order is " + order.getStatus());
    }
    private void releaseCourier(Delivery delivery, CurrentUser user) { if (delivery.getCourierId() != null) { Courier courier = loadCourier(delivery.getCourierId(), user); long remaining = carrierAssignments.activeLoadExcluding(courier.getId(), delivery.getId()); courier.release(Math.toIntExact(remaining)); courier.markUpdated(user.userId()); couriers.save(courier); } }
    private Delivery mutable(UUID id, CurrentUser user) { Delivery d = loadDelivery(id, user); authorizeOutlet(d.getOutletId(), user, MANAGE); return d; }
    private DeliveryDetail detail(Delivery delivery, Order order) { return new DeliveryDetail(summary(delivery, order), history.findAllByDeliveryIdOrderByChangedAtAscIdAsc(delivery.getId()).stream().map(DeliveryHistoryResponse::from).toList()); }
    private DeliverySummary summary(Delivery delivery, Order order) { return DeliverySummary.from(delivery, order, actions(delivery, order)); }
    private CourierResponse carrierResponse(Courier courier) {
        Set<UUID> zoneIds = carrierZones.findAllByCarrierId(courier.getId()).stream()
                .map(CarrierZoneEligibility::getZoneId).collect(Collectors.toUnmodifiableSet());
        return CourierResponse.from(courier, zoneIds, carrierAssignments.activeLoad(courier.getId()));
    }
    private CourierResponse carrierResponseIncludingDeleted(Courier courier) {
        return CourierResponse.from(courier, Set.of(), carrierAssignments.activeLoad(courier.getId()));
    }
    private void replaceEligibleZones(Courier courier, Set<UUID> requestedZoneIds,
            CurrentUser user) {
        Set<UUID> zoneIds = requestedZoneIds == null ? Set.of() : Set.copyOf(requestedZoneIds);
        for (UUID zoneId : zoneIds) {
            DeliveryZone zone = loadZone(zoneId, user);
            if (!zone.getOutletId().equals(courier.getOutletId())) {
                throw new IllegalArgumentException("eligible zones must belong to the carrier outlet");
            }
        }
        carrierZoneSynchronizer.synchronize(
                user.ikalCompanyId(), courier, zoneIds, user.userId(), clock.instant());
    }
    private static void requireVersion(BaseEntity entity, Long expectedVersion) {
        if (expectedVersion == null || !Objects.equals(entity.getVersion(), expectedVersion)) {
            throw new IllegalStateException("carrier data changed; reload before saving");
        }
    }
    static List<DeliveryAction> actions(Delivery delivery, Order order) {
        List<DeliveryAction> actions = new ArrayList<>();
        switch (delivery.getStatus()) {
            case UNASSIGNED -> {
                actions.add(DeliveryAction.ASSIGN);
                actions.add(DeliveryAction.FAILED);
            }
            case ASSIGNED -> {
                actions.add(DeliveryAction.ASSIGN);
                if (order.getStatus() == OrderStatus.READY) actions.add(DeliveryAction.PICKED_UP);
                actions.add(DeliveryAction.FAILED);
            }
            case PICKED_UP -> {
                actions.add(DeliveryAction.ASSIGN);
                if (order.getStatus() == OrderStatus.READY
                        || order.getStatus() == OrderStatus.OUT_FOR_DELIVERY
                        || order.getStatus() == OrderStatus.COMPLETED) {
                    actions.add(DeliveryAction.OUT_FOR_DELIVERY);
                }
                actions.add(DeliveryAction.UPDATE_LOCATION);
                actions.add(DeliveryAction.FAILED);
            }
            case OUT_FOR_DELIVERY -> {
                actions.add(DeliveryAction.ASSIGN);
                if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY
                        || order.getStatus() == OrderStatus.COMPLETED) {
                    actions.add(DeliveryAction.DELIVERED);
                }
                actions.add(DeliveryAction.UPDATE_LOCATION);
                actions.add(DeliveryAction.FAILED);
            }
            default -> { }
        }
        return List.copyOf(actions);
    }
    private void configure(DeliveryZone zone, DeliveryZoneRequest r) { zone.configure(r.geometryType(), r.centerLatitude(), r.centerLongitude(), r.radiusKm(), r.geoJson(), r.decimalDeliveryFee(), r.decimalMinimumOrder(), r.estimatedMinutes(), r.currency(), r.status()); }
    private DeliveryZone loadZone(UUID id, CurrentUser u) { return zones.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, u.ikalCompanyId()).orElseThrow(() -> unavailable("delivery zone")); }
    private Courier loadCourier(UUID id, CurrentUser u) { return couriers.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, u.ikalCompanyId()).orElseThrow(() -> unavailable("courier")); }
    private Delivery loadDelivery(UUID id, CurrentUser u) { return deliveries.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, u.ikalCompanyId()).orElseThrow(() -> unavailable("delivery")); }
    private Order loadOrder(Delivery d, CurrentUser u) { return orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(d.getOrderId(), u.ikalCompanyId()).orElseThrow(() -> unavailable("delivery")); }
    private static Order requireOrder(Order o) { if (o == null) throw unavailable("delivery"); return o; }
    private Outlet requireOutlet(UUID id, CurrentUser u) { return outlets.findAccessibleById(id).filter(o -> o.belongsToIkalCompany(u.ikalCompanyId())).orElseThrow(() -> unavailable("outlet")); }
    private void authorizeSearch(UUID outletId, CurrentUser user) { if (outletId != null) { authorizeOutletRead(outletId, user); return; } if (user.isCeo() || user.allowedOutletIds().isEmpty()) requireRead(user, RequiredScope.ikalCompany(user.ikalCompanyId())); else for (UUID allowed : user.allowedOutletIds()) requireRead(user, RequiredScope.outlet(allowed)); }
    private void authorizeOutletRead(UUID outletId, CurrentUser user) { if (user.allowedOutletIds().contains(outletId)) { requireRead(user, RequiredScope.outlet(outletId)); return; } if (user.isCeo() || user.allowedOutletIds().isEmpty()) { requireRead(user, RequiredScope.ikalCompany(user.ikalCompanyId())); return; } requireRead(user, RequiredScope.ikalCompany(user.ikalCompanyId())); throw unavailable("delivery"); }
    private void requireRead(CurrentUser user, RequiredScope scope) { permissions.requireAny(user, List.of(READ, MANAGE), scope); }
    private void authorizeOutlet(UUID outletId, CurrentUser user, String permission) { if (user.allowedOutletIds().contains(outletId)) { permissions.require(user, permission, RequiredScope.outlet(outletId)); return; } if (user.isCeo() || user.allowedOutletIds().isEmpty()) { permissions.require(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId())); return; } permissions.require(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId())); throw unavailable("delivery"); }
    private static boolean visibleOutlet(UUID outletId, CurrentUser user) { return user.isCeo() || user.allowedOutletIds().isEmpty() || user.allowedOutletIds().contains(outletId); }
    private UUID replay(CurrentUser user, String key, String operation, String fingerprint) { String normalized = requireKey(key); return receipts.findByCompanyIdAndKey(user.ikalCompanyId(), normalized).map(r -> { if (!r.getOperation().equals(operation) || !r.getFingerprint().equals(fingerprint)) throw new IllegalStateException("Idempotency-Key was reused with a different delivery command"); return r.getResourceId(); }).orElse(null); }
    private void receipt(CurrentUser user, String key, String operation, String fingerprint, UUID resourceId) { receipts.save(new DeliveryCommandReceipt(user.ikalCompanyId(), requireKey(key), operation, fingerprint, resourceId)); }
    private static String requireKey(String key) { if (key == null || !key.trim().matches("[A-Za-z0-9._:-]{8,128}")) throw new IllegalArgumentException("Idempotency-Key is required and must be 8-128 safe characters"); return key.trim(); }
    private static String fingerprint(String operation, Object request) { try { MessageDigest digest = MessageDigest.getInstance("SHA-256"); return HexFormat.of().formatHex(digest.digest((operation + "|" + Objects.toString(request, "")).getBytes(StandardCharsets.UTF_8))); } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); } }
    private void audit(String action, String type, UUID id, String details, CurrentUser user) { audits.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(), action, type, id).withDetails(details == null ? null : "{\"transition\":\"" + details + "\"}")); }
    private static NotFoundOrAccessDeniedException unavailable(String resource) { return NotFoundOrAccessDeniedException.forResource(resource); }
}
