package com.ikal.ops.delivery.repository;

import com.ikal.ops.delivery.domain.CarrierWhatsAppDispatch;
import com.ikal.ops.delivery.domain.CarrierWhatsAppDispatchStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CarrierWhatsAppDispatchRepository
        extends JpaRepository<CarrierWhatsAppDispatch, UUID> {
    List<CarrierWhatsAppDispatch> findAllByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            Collection<CarrierWhatsAppDispatchStatus> statuses, Instant now, Pageable pageable);
    List<CarrierWhatsAppDispatch> findAllByDeliveryIdAndStatusIn(UUID deliveryId,
            Collection<CarrierWhatsAppDispatchStatus> statuses);
}
