package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.CustomerConsentHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerConsentHistoryRepository
        extends JpaRepository<CustomerConsentHistory, UUID> {
    List<CustomerConsentHistory> findAllByCustomerIdOrderByOccurredAtDescIdDesc(UUID customerId);
}
