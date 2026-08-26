package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ModifierRepository extends JpaRepository<Modifier, UUID> {

    @Query("select modifier from Modifier modifier where modifier.id = :id and modifier.deletedAt is null")
    Optional<Modifier> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select modifier from Modifier modifier
            where modifier.modifierGroupId in :modifierGroupIds
              and modifier.deletedAt is null
              and modifier.status = com.ikal.ops.menu.domain.ModifierStatus.ACTIVE
            order by modifier.modifierGroupId asc, modifier.nameEn asc
            """)
    List<Modifier> findActiveAccessibleByModifierGroupIds(
            @Param("modifierGroupIds") Collection<UUID> modifierGroupIds);

    @Query("""
            select modifier
            from Modifier modifier
            where modifier.modifierGroupId = :modifierGroupId
              and modifier.deletedAt is null
              and (:status is null or modifier.status = :status)
              and (cast(:query as string) is null
                   or lower(modifier.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(modifier.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by modifier.nameEn asc
            """)
    List<Modifier> searchAccessible(
            @Param("modifierGroupId") UUID modifierGroupId,
            @Param("status") ModifierStatus status,
            @Param("query") String query);
}
