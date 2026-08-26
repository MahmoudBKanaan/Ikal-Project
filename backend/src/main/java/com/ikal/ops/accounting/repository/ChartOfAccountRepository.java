package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.ChartOfAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChartOfAccountRepository extends JpaRepository<ChartOfAccount, UUID> {
    Optional<ChartOfAccount> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID company);
    List<ChartOfAccount> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCode(UUID company);
    boolean existsByLegalEntityIdAndCodeAndDeletedAtIsNull(UUID legal, String code);
    Optional<ChartOfAccount> findByIkalCompanyIdAndLegalEntityIdAndCodeAndDeletedAtIsNull(UUID company, UUID legal, String code);
    List<ChartOfAccount> findAllByParentAccountIdAndDeletedAtIsNull(UUID parent);
}
