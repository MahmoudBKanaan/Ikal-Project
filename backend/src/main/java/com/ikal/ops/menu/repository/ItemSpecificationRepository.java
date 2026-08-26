package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.SpecificationType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemSpecificationRepository extends JpaRepository<ItemSpecification, UUID> {

    @Query("""
            select specification from ItemSpecification specification
            where specification.id = :id and specification.deletedAt is null
            """)
    Optional<ItemSpecification> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select specification from ItemSpecification specification
            where specification.menuItemId in :menuItemIds
              and specification.deletedAt is null
            order by specification.menuItemId asc, specification.nameEn asc
            """)
    List<ItemSpecification> findAccessibleByMenuItemIds(
            @Param("menuItemIds") Collection<UUID> menuItemIds);

    @Query("""
            select specification
            from ItemSpecification specification
            where specification.menuItemId = :menuItemId
              and specification.deletedAt is null
              and (:type is null or specification.type = :type)
              and (cast(:query as string) is null
                   or lower(specification.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(specification.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by specification.nameEn asc
            """)
    List<ItemSpecification> searchAccessible(
            @Param("menuItemId") UUID menuItemId,
            @Param("type") SpecificationType type,
            @Param("query") String query);
}
