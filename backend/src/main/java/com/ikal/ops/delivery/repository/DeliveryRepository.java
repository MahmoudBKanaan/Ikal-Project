package com.ikal.ops.delivery.repository;

import com.ikal.ops.delivery.domain.Delivery;
import com.ikal.ops.delivery.domain.DeliveryStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {
    boolean existsByOrderId(UUID orderId);

    Optional<Delivery> findByOrderIdAndDeletedAtIsNull(UUID orderId);
    List<Delivery> findAllByIkalCompanyIdAndOutletIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID companyId, UUID outletId);
    List<Delivery> findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(UUID companyId, DeliveryStatus status);
    List<Delivery> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID companyId);
    Optional<Delivery> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);

    Optional<Delivery> findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNull(
            UUID orderId, UUID companyId);

    long countByCourierIdAndStatusInAndDeletedAtIsNull(UUID courierId,
            Collection<DeliveryStatus> statuses);

    long countByCourierIdAndIdNotAndStatusInAndDeletedAtIsNull(UUID courierId,
            UUID excludedDeliveryId, Collection<DeliveryStatus> statuses);
}
