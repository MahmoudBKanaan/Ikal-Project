package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.ConsentType;
import com.ikal.ops.customer.domain.CustomerConsent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerConsentRepository extends JpaRepository<CustomerConsent, UUID> {
    Optional<CustomerConsent> findByIdAndDeletedAtIsNull(UUID id);

    Optional<CustomerConsent> findByCustomerIdAndTypeAndDeletedAtIsNull(
            UUID customerId, ConsentType type);

    List<CustomerConsent> findAllByCustomerIdAndDeletedAtIsNullOrderByTypeAsc(UUID customerId);
}
