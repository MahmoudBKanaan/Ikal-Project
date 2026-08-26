package com.ikal.ops.delivery.repository;

import com.ikal.ops.delivery.domain.CarrierAssignmentPolicy;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CarrierAssignmentPolicyRepository
        extends JpaRepository<CarrierAssignmentPolicy, UUID> {
    Optional<CarrierAssignmentPolicy> findByIkalCompanyIdAndOutletIdAndDeletedAtIsNull(
            UUID companyId, UUID outletId);
}
