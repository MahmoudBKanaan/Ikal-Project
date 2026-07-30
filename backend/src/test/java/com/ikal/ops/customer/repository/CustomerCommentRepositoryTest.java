package com.ikal.ops.customer.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.customer.domain.CommentStatus;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class CustomerCommentRepositoryTest {
    @Test
    void exposesModeratedTargetAndOwnershipQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(CustomerCommentRepository.class);
        assertReturn("findByIdAndDeletedAtIsNull", java.util.Optional.class, UUID.class);
        assertReturn("findByMenuItemIdAndStatusAndDeletedAtIsNull", java.util.List.class,
                UUID.class, CommentStatus.class);
        assertReturn("findByOrderIdAndDeletedAtIsNull", java.util.List.class, UUID.class);
        assertReturn("findByCustomerIdAndDeletedAtIsNull", java.util.List.class, UUID.class);
    }

    @Test
    void exposesNoUnmoderatedMenuItemQueryForPublicDisplay() {
        assertThatThrownBy(() -> CustomerCommentRepository.class.getMethod(
                        "findByMenuItemIdAndDeletedAtIsNull", UUID.class))
                .isInstanceOf(NoSuchMethodException.class);
    }

    private static void assertReturn(String name, Class<?> returnType, Class<?>... parameters)
            throws Exception {
        Method method = CustomerCommentRepository.class.getMethod(name, parameters);
        assertThat(method.getReturnType()).isEqualTo(returnType);
    }
}
