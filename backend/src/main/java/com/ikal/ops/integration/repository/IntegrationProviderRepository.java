package com.ikal.ops.integration.repository;

import com.ikal.ops.integration.domain.IntegrationProvider;
import com.ikal.ops.integration.domain.IntegrationProviderStatus;
import com.ikal.ops.integration.domain.IntegrationProviderType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IntegrationProviderRepository extends JpaRepository<IntegrationProvider, UUID> {
    Optional<IntegrationProvider> findByIdAndDeletedAtIsNull(UUID id);
    Optional<IntegrationProvider> findByCodeAndDeletedAtIsNull(String code);
    boolean existsByCodeAndDeletedAtIsNull(String code);
    List<IntegrationProvider> findAllByStatusAndDeletedAtIsNullOrderByCodeAsc(
            IntegrationProviderStatus status);
    List<IntegrationProvider> findAllByTypeAndStatusAndDeletedAtIsNullOrderByCodeAsc(
            IntegrationProviderType type, IntegrationProviderStatus status);
    Page<IntegrationProvider> findAllByDeletedAtIsNullOrderByCodeAsc(Pageable pageable);
    List<IntegrationProvider> findAllByDeletedAtIsNullOrderByCodeAsc();
}
