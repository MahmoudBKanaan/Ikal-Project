package com.ikal.ops.delivery.repository;

import com.ikal.ops.delivery.domain.Courier;
import com.ikal.ops.delivery.domain.CourierAvailability;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface CourierRepository extends JpaRepository<Courier, UUID> {
    List<Courier> findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByDisplayNameAsc(UUID companyId, UUID outletId);
    List<Courier> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByDisplayNameAsc(UUID companyId);
    List<Courier> findAllByIkalCompanyIdAndAvailabilityAndDeletedAtIsNullOrderByDisplayNameAsc(UUID companyId, CourierAvailability availability);
    Optional<Courier> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Courier> findAllByIkalCompanyIdAndOutletIdAndStatusAndDeletedAtIsNullOrderByDisplayNameAsc(
            UUID companyId, UUID outletId, com.ikal.ops.delivery.domain.CourierStatus status);
}
