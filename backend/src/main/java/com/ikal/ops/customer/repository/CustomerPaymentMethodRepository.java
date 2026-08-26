package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.CustomerPaymentMethod;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerPaymentMethodRepository
        extends JpaRepository<CustomerPaymentMethod, UUID> {
    List<CustomerPaymentMethod>
            findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultMethodDescCreatedAtAsc(UUID customerId);

    Optional<CustomerPaymentMethod> findByIdAndDeletedAtIsNull(UUID id);

    Optional<CustomerPaymentMethod>
            findByCustomerIdAndDefaultMethodTrueAndDeletedAtIsNull(UUID customerId);

    Optional<CustomerPaymentMethod>
            findByProviderAndProviderPaymentMethodIdAndDeletedAtIsNull(
                    String provider, String providerPaymentMethodId);
}
