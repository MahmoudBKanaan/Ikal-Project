package com.ikal.ops.order.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

class OrderItemModifierRepositoryTest {
    @Test
    void exposesOrderItemScopedSoftDeleteAwareQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(OrderItemModifierRepository.class);
        assertThat(OrderItemModifierRepository.class.getMethod(
                "findByIdAndOrderItemIdAndDeletedAtIsNull",UUID.class,UUID.class).getReturnType())
                .isEqualTo(Optional.class);
        assertThat(OrderItemModifierRepository.class.getMethod(
                "findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc",UUID.class)
                .getReturnType()).isEqualTo(List.class);
        assertThat(OrderItemModifierRepository.class.getMethod(
                "existsByOrderItemIdAndModifierIdAndDeletedAtIsNull",UUID.class,UUID.class)
                .getReturnType()).isEqualTo(boolean.class);
    }
}
