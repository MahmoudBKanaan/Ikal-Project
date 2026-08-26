package com.ikal.ops.delivery.repository;

import com.ikal.ops.delivery.domain.DeliveryZone;
import com.ikal.ops.delivery.domain.DeliveryZoneStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryZoneRepository extends JpaRepository<DeliveryZone, UUID> {
    List<DeliveryZone> findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByNameEnAsc(UUID companyId, UUID outletId);
    List<DeliveryZone> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEnAsc(UUID companyId);
    List<DeliveryZone> findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByNameEnAsc(UUID companyId, DeliveryZoneStatus status);
    Optional<DeliveryZone> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);
    Optional<DeliveryZone> findFirstByIkalCompanyIdAndOutletIdAndStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
            UUID companyId, UUID outletId, DeliveryZoneStatus status);
}
