package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.CustomerAddress;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, UUID> {
    Optional<CustomerAddress> findByIdAndDeletedAtIsNull(UUID id);

    List<CustomerAddress> findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc(
            UUID customerId);

    Optional<CustomerAddress> findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(UUID customerId);
}
