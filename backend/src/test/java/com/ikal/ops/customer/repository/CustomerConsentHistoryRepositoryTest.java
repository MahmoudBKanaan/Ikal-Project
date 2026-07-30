package com.ikal.ops.customer.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class CustomerConsentHistoryRepositoryTest {

    @Test
    void exposesCustomerScopedNewestFirstConsentEvidenceQuery() throws Exception {
        assertThat(JpaRepository.class)
                .isAssignableFrom(CustomerConsentHistoryRepository.class);

        Method history = CustomerConsentHistoryRepository.class.getMethod(
                "findAllByCustomerIdOrderByOccurredAtDescIdDesc", UUID.class);

        assertThat(history.getReturnType()).isEqualTo(List.class);
    }
}
