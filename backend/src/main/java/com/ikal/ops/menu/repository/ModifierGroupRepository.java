package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.ModifierGroup;
import com.ikal.ops.menu.domain.ModifierGroupStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ModifierGroupRepository extends JpaRepository<ModifierGroup, UUID> {

    @Query("""
            select modifierGroup from ModifierGroup modifierGroup
            where modifierGroup.id = :id and modifierGroup.deletedAt is null
            """)
    Optional<ModifierGroup> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select modifierGroup from ModifierGroup modifierGroup
            where modifierGroup.id in :ids and modifierGroup.deletedAt is null
            """)
    List<ModifierGroup> findAccessibleByIds(@Param("ids") Collection<UUID> ids);

    @Query("""
            select modifierGroup
            from ModifierGroup modifierGroup
            where modifierGroup.brandId = :brandId
              and modifierGroup.deletedAt is null
              and (:status is null or modifierGroup.status = :status)
              and (cast(:query as string) is null
                   or lower(modifierGroup.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(modifierGroup.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by modifierGroup.nameEn asc
            """)
    List<ModifierGroup> searchAccessible(
            @Param("brandId") UUID brandId,
            @Param("status") ModifierGroupStatus status,
            @Param("query") String query);
}
