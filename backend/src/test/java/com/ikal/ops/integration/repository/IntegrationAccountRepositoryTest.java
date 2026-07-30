package com.ikal.ops.integration.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.integration.domain.IntegrationAccountStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class IntegrationAccountRepositoryTest {
    @Test
    void exposesOnlySoftDeleteAwareIdentityAndScopeQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(IntegrationAccountRepository.class);
        assertReturn("findByIdAndDeletedAtIsNull", Optional.class, UUID.class);
        assertReturn("findByProviderIdAndExternalAccountIdAndDeletedAtIsNull", Optional.class,
                UUID.class, String.class);
        assertReturn("existsByProviderIdAndExternalAccountIdAndDeletedAtIsNull", boolean.class,
                UUID.class, String.class);
        assertReturn("findAllByProviderIdAndStatusAndDeletedAtIsNullOrderByDisplayNameAsc",
                List.class, UUID.class, IntegrationAccountStatus.class);
        assertReturn("findAllByLegalEntityIdAndDeletedAtIsNullOrderByDisplayNameAsc", List.class,
                UUID.class);
        assertReturn("findAllByBrandIdAndDeletedAtIsNullOrderByDisplayNameAsc", List.class,
                UUID.class);
    }

    private static void assertReturn(String method, Class<?> returnType, Class<?>... parameters)
            throws Exception {
        assertThat(IntegrationAccountRepository.class.getMethod(method, parameters).getReturnType())
                .isEqualTo(returnType);
    }
}
