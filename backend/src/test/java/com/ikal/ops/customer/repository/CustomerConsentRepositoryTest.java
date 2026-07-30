package com.ikal.ops.customer.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.customer.domain.ConsentType;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class CustomerConsentRepositoryTest {
    @Test
    void exposesSoftDeleteAwareCustomerConsentQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(CustomerConsentRepository.class);
        Method byId = CustomerConsentRepository.class.getMethod(
                "findByIdAndDeletedAtIsNull", UUID.class);
        Method byType = CustomerConsentRepository.class.getMethod(
                "findByCustomerIdAndTypeAndDeletedAtIsNull", UUID.class, ConsentType.class);
        Method list = CustomerConsentRepository.class.getMethod(
                "findAllByCustomerIdAndDeletedAtIsNullOrderByTypeAsc", UUID.class);

        assertThat(byId.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(byType.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(list.getReturnType()).isEqualTo(java.util.List.class);
    }
}
