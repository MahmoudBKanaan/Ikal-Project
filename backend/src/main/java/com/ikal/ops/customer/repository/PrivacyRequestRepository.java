package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.PrivacyRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrivacyRequestRepository extends JpaRepository<PrivacyRequest, UUID> {
    Optional<PrivacyRequest> findByIdAndDeletedAtIsNull(UUID id);

    List<PrivacyRequest> findAllByCustomerIdAndDeletedAtIsNullOrderBySubmittedAtDesc(UUID customerId);
}
