package com.ikal.ops.delivery.service;

import com.ikal.ops.delivery.domain.CarrierZoneEligibility;
import com.ikal.ops.delivery.domain.Courier;
import com.ikal.ops.delivery.repository.CarrierZoneEligibilityRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Synchronizes carrier coverage without reinserting unchanged unique links. */
@Service
public class CarrierZoneEligibilitySynchronizer {
    private final CarrierZoneEligibilityRepository eligibility;

    public CarrierZoneEligibilitySynchronizer(CarrierZoneEligibilityRepository eligibility) {
        this.eligibility = eligibility;
    }

    public void synchronize(UUID companyId, Courier carrier, Set<UUID> requestedZoneIds,
            UUID actorId, Instant now) {
        Set<UUID> requested = requestedZoneIds == null ? Set.of() : Set.copyOf(requestedZoneIds);
        Map<UUID, CarrierZoneEligibility> existingByZone = eligibility
                .findAllByCarrierId(carrier.getId()).stream()
                .collect(Collectors.toMap(CarrierZoneEligibility::getZoneId, Function.identity()));

        List<CarrierZoneEligibility> removed = existingByZone.entrySet().stream()
                .filter(entry -> !requested.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        if (!removed.isEmpty()) eligibility.deleteAllInBatch(removed);

        List<CarrierZoneEligibility> added = requested.stream()
                .filter(zoneId -> !existingByZone.containsKey(zoneId))
                .map(zoneId -> new CarrierZoneEligibility(
                        companyId, carrier.getId(), zoneId, actorId, now))
                .toList();
        if (!added.isEmpty()) eligibility.saveAll(added);
    }
}
