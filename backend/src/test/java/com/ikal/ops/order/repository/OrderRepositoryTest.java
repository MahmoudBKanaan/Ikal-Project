package com.ikal.ops.order.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

class OrderRepositoryTest {
    @Test
    void exposesOnlyCompanyBrandCustomerAndSoftDeleteAwareBusinessQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(OrderRepository.class);
        assertReturn("findByIdAndIkalCompanyIdAndDeletedAtIsNull",Optional.class,UUID.class,UUID.class);
        assertReturn("findByIdAndBrandIdAndDeletedAtIsNull",Optional.class,UUID.class,UUID.class);
        assertReturn("findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",List.class,
                UUID.class,OrderStatus.class);
        assertReturn("findAllByLegalEntityIdAndDeletedAtIsNullOrderByCreatedAtDesc",List.class,
                UUID.class);
        assertReturn("findAllByOutletIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",List.class,
                UUID.class,OrderStatus.class);
        assertReturn("findAllByKitchenIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",List.class,
                UUID.class,OrderStatus.class);
        assertReturn("findAllBySalesChannelIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",
                List.class,UUID.class,OrderStatus.class);
        assertReturn("findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc",List.class,UUID.class);
    }
    private static void assertReturn(String name,Class<?> type,Class<?>... parameters) throws Exception {
        assertThat(OrderRepository.class.getMethod(name,parameters).getReturnType()).isEqualTo(type);
    }
}
