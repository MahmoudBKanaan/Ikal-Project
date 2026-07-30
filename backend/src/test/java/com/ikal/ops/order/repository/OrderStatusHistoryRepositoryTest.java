package com.ikal.ops.order.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderStatusHistoryRepositoryTest {
    @Test
    void exposesAppendAndOrderedHistoryOnly() throws Exception {
        assertThat(OrderStatusHistoryRepository.class.getDeclaredMethods())
                .extracting(java.lang.reflect.Method::getName)
                .containsExactlyInAnyOrder("save","findAllByOrderIdOrderByChangedAtAsc")
                .doesNotContain("delete","deleteById","saveAll");
        assertThat(OrderStatusHistoryRepository.class.getMethod(
                "findAllByOrderIdOrderByChangedAtAsc",UUID.class).getReturnType()).isEqualTo(List.class);
    }
}
