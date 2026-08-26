package com.ikal.ops.organization.repository;

import com.ikal.ops.organization.domain.CostCenter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CostCenterRepository extends JpaRepository<CostCenter, UUID> {

    @Query("""
            select costCenter
            from CostCenter costCenter
            where costCenter.id = :id
              and costCenter.ikalCompanyId = :ikalCompanyId
              and costCenter.deletedAt is null
            """)
    Optional<CostCenter> findAccessibleById(
            @Param("id") UUID id, @Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select costCenter
            from CostCenter costCenter
            where costCenter.ikalCompanyId = :ikalCompanyId
              and costCenter.deletedAt is null
            order by costCenter.code asc, costCenter.id asc
            """)
    List<CostCenter> searchAccessible(@Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select count(costCenter) > 0
            from CostCenter costCenter
            where costCenter.legalEntityId = :legalEntityId
              and lower(costCenter.code) = lower(:code)
              and costCenter.deletedAt is null
              and (:excludeId is null or costCenter.id <> :excludeId)
            """)
    boolean existsByLegalEntityAndCode(
            @Param("legalEntityId") UUID legalEntityId,
            @Param("code") String code,
            @Param("excludeId") UUID excludeId);
}
