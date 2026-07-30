package com.ikal.ops.order.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.domain.OrderItemStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

class OrderItemRepositoryTest {
    @Test
    void exposesOrderScopedSoftDeleteAwareQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(OrderItemRepository.class);
        assertThat(OrderItemRepository.class.getMethod("findByIdAndOrderIdAndDeletedAtIsNull",
                UUID.class,UUID.class).getReturnType()).isEqualTo(Optional.class);
        assertThat(OrderItemRepository.class.getMethod(
                "findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc",UUID.class).getReturnType())
                .isEqualTo(List.class);
        assertThat(OrderItemRepository.class.getMethod(
                "findAllByOrderIdAndStatusAndDeletedAtIsNullOrderByCreatedAtAsc",
                UUID.class,OrderItemStatus.class).getReturnType()).isEqualTo(List.class);
    }
}
