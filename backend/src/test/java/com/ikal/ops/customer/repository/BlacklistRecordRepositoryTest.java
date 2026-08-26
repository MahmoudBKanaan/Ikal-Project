package com.ikal.ops.customer.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.customer.domain.BlacklistStatus;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class BlacklistRecordRepositoryTest {
    @Test
    void exposesSoftDeleteAwareStatusAndHistoryQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(BlacklistRecordRepository.class);
        Method byId = BlacklistRecordRepository.class.getMethod(
                "findByIdAndDeletedAtIsNull", UUID.class);
        Method active = BlacklistRecordRepository.class.getMethod(
                "existsByCustomerIdAndScopeTypeAndScopeIdAndStatusAndDeletedAtIsNull",
                UUID.class,
                com.ikal.ops.security.ScopeType.class,
                UUID.class,
                BlacklistStatus.class);
        Method history = BlacklistRecordRepository.class.getMethod(
                "findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc", UUID.class);

        assertThat(byId.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(active.getReturnType()).isEqualTo(boolean.class);
        assertThat(history.getReturnType()).isEqualTo(java.util.List.class);
    }
}
