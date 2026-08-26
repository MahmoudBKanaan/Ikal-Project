package com.ikal.ops.delivery.repository;

import com.ikal.ops.delivery.domain.DeliveryLocationUpdate;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryLocationUpdateRepository extends JpaRepository<DeliveryLocationUpdate, UUID> {}
