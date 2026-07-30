package com.ikal.ops.integration.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.integration.domain.IntegrationProvider;
import com.ikal.ops.integration.domain.IntegrationProviderStatus;
import com.ikal.ops.integration.domain.IntegrationProviderType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class IntegrationProviderRepositoryTest {
    @Test
    void exposesSoftDeleteAwareProviderCatalogQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(IntegrationProviderRepository.class);
        assertThat(IntegrationProviderRepository.class.getMethod(
                "findByIdAndDeletedAtIsNull", UUID.class).getReturnType()).isEqualTo(Optional.class);
        assertThat(IntegrationProviderRepository.class.getMethod(
                "findByCodeAndDeletedAtIsNull", String.class).getReturnType()).isEqualTo(Optional.class);
        assertThat(IntegrationProviderRepository.class.getMethod(
                "existsByCodeAndDeletedAtIsNull", String.class).getReturnType())
                .isEqualTo(boolean.class);
        assertThat(IntegrationProviderRepository.class.getMethod(
                "findAllByStatusAndDeletedAtIsNullOrderByCodeAsc",
                IntegrationProviderStatus.class).getReturnType()).isEqualTo(List.class);
        assertThat(IntegrationProviderRepository.class.getMethod(
                "findAllByTypeAndStatusAndDeletedAtIsNullOrderByCodeAsc",
                IntegrationProviderType.class, IntegrationProviderStatus.class).getReturnType())
                .isEqualTo(List.class);
    }

    @Test
    void repositoryIsTypedToIntegrationProviderUuidIdentity() {
        assertThat(IntegrationProviderRepository.class.getGenericInterfaces())
                .anyMatch(type -> type.getTypeName().contains(IntegrationProvider.class.getName())
                        && type.getTypeName().contains(UUID.class.getName()));
    }
}
