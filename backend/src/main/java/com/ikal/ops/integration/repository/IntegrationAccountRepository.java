package com.ikal.ops.integration.repository;

import com.ikal.ops.integration.domain.IntegrationAccount;
import com.ikal.ops.integration.domain.IntegrationAccountStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntegrationAccountRepository extends JpaRepository<IntegrationAccount, UUID> {
    Optional<IntegrationAccount> findByIdAndDeletedAtIsNull(UUID id);
    Optional<IntegrationAccount> findByProviderIdAndExternalAccountIdAndDeletedAtIsNull(
            UUID providerId, String externalAccountId);
    boolean existsByProviderIdAndExternalAccountIdAndDeletedAtIsNull(
            UUID providerId, String externalAccountId);
    List<IntegrationAccount> findAllByProviderIdAndStatusAndDeletedAtIsNullOrderByDisplayNameAsc(
            UUID providerId, IntegrationAccountStatus status);
    List<IntegrationAccount> findAllByLegalEntityIdAndDeletedAtIsNullOrderByDisplayNameAsc(
            UUID legalEntityId);
    List<IntegrationAccount> findAllByBrandIdAndDeletedAtIsNullOrderByDisplayNameAsc(UUID brandId);
}
