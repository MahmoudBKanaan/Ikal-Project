package com.ikal.ops.legalentity.repository;

import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LegalEntityRepository extends JpaRepository<LegalEntity, UUID> {

    Optional<LegalEntity> findByCommercialRegistrationNumber(String commercialRegistrationNumber);

    @Query("""
            select legalEntity
            from LegalEntity legalEntity
            where legalEntity.id = :id
              and legalEntity.deletedAt is null
            """)
    Optional<LegalEntity> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select legalEntity
            from LegalEntity legalEntity
            where legalEntity.ikalCompanyId = :ikalCompanyId
              and legalEntity.deletedAt is null
              and (:brandId is null or exists (
                    select brand.id
                    from Brand brand
                    where brand.id = :brandId
                      and brand.legalEntityId = legalEntity.id
                      and brand.deletedAt is null
                  ))
              and (:status is null or legalEntity.status = :status)
              and (cast(:query as string) is null
                   or lower(legalEntity.legalNameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(legalEntity.legalNameAr) like lower(concat('%', cast(:query as string), '%'))
                   or lower(legalEntity.commercialRegistrationNumber) like lower(concat('%', cast(:query as string), '%')))
            order by legalEntity.legalNameEn asc
            """)
    List<LegalEntity> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("brandId") UUID brandId,
            @Param("status") LegalEntityStatus status,
            @Param("query") String query);
}
