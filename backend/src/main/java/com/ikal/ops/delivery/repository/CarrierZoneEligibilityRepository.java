package com.ikal.ops.delivery.repository;

import com.ikal.ops.delivery.domain.CarrierZoneEligibility;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CarrierZoneEligibilityRepository
        extends JpaRepository<CarrierZoneEligibility, UUID> {
    List<CarrierZoneEligibility> findAllByCarrierIdIn(Collection<UUID> carrierIds);
    List<CarrierZoneEligibility> findAllByCarrierId(UUID carrierId);
    void deleteAllByCarrierId(UUID carrierId);
}
