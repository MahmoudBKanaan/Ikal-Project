package com.ikal.ops.customer.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.customer.domain.RatingStatus;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class CustomerRatingRepositoryTest {
    @Test
    void exposesModeratedOwnershipAndDuplicateQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(CustomerRatingRepository.class);
        assertReturn("findByIdAndDeletedAtIsNull", java.util.Optional.class, UUID.class);
        assertReturn("findByMenuItemIdAndStatusAndDeletedAtIsNull", java.util.List.class,
                UUID.class, RatingStatus.class);
        assertReturn(
                "findByMenuItemIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",
                java.util.List.class,
                UUID.class,
                RatingStatus.class);
        assertReturn("findByCustomerIdAndDeletedAtIsNull", java.util.List.class, UUID.class);
        assertReturn("existsByCustomerIdAndOrderIdAndMenuItemIdAndDeletedAtIsNull",
                boolean.class, UUID.class, UUID.class, UUID.class);
        assertReturn("existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull",
                boolean.class, UUID.class, UUID.class);
    }

    private static void assertReturn(String name, Class<?> returnType, Class<?>... parameters)
            throws Exception {
        Method method = CustomerRatingRepository.class.getMethod(name, parameters);
        assertThat(method.getReturnType()).isEqualTo(returnType);
    }
}
