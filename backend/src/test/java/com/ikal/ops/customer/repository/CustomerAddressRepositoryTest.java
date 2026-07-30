package com.ikal.ops.customer.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class CustomerAddressRepositoryTest {
    @Test
    void exposesSoftDeleteAwareOwnershipAndDefaultQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(CustomerAddressRepository.class);
        Method byId = CustomerAddressRepository.class.getMethod(
                "findByIdAndDeletedAtIsNull", UUID.class);
        Method list = CustomerAddressRepository.class.getMethod(
                "findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultAddressDescCreatedAtAsc",
                UUID.class);
        Method defaultAddress = CustomerAddressRepository.class.getMethod(
                "findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull", UUID.class);

        assertThat(byId.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(list.getReturnType()).isEqualTo(java.util.List.class);
        assertThat(defaultAddress.getReturnType()).isEqualTo(java.util.Optional.class);
    }
}
