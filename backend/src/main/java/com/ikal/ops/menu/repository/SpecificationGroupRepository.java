package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.SpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroupStatus;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpecificationGroupRepository extends JpaRepository<SpecificationGroup, UUID> {

    @Query("""
            select specificationGroup
            from SpecificationGroup specificationGroup
            where specificationGroup.id in :ids
              and specificationGroup.deletedAt is null
            """)
    List<SpecificationGroup> findAccessibleByIds(@Param("ids") Collection<UUID> ids);

    @Query("""
            select specificationGroup
            from SpecificationGroup specificationGroup
            where specificationGroup.id = :id
              and specificationGroup.deletedAt is null
            """)
    Optional<SpecificationGroup> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select specificationGroup
            from SpecificationGroup specificationGroup
            where specificationGroup.brandId = :brandId
              and specificationGroup.deletedAt is null
              and (:status is null or specificationGroup.status = :status)
              and (cast(:query as string) is null
                   or lower(specificationGroup.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(specificationGroup.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by specificationGroup.nameEn asc
            """)
    List<SpecificationGroup> searchAccessible(
            @Param("brandId") UUID brandId,
            @Param("status") SpecificationGroupStatus status,
            @Param("query") String query);
}
