package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.MenuItemSpecificationGroup;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuItemSpecificationGroupRepository extends JpaRepository<MenuItemSpecificationGroup, UUID> {

    @Query("""
            select assignment
            from MenuItemSpecificationGroup assignment
            where assignment.menuItemId in :itemIds
              and assignment.deletedAt is null
            order by assignment.menuItemId asc, assignment.sortOrder asc
            """)
    List<MenuItemSpecificationGroup> findAccessibleByMenuItemIds(
            @Param("itemIds") Collection<UUID> itemIds);

    @Query("""
            select assignment
            from MenuItemSpecificationGroup assignment
            where assignment.menuItemId = :itemId
              and assignment.deletedAt is null
            order by assignment.sortOrder asc
            """)
    List<MenuItemSpecificationGroup> findAccessibleByMenuItemId(@Param("itemId") UUID itemId);

    @Query("""
            select assignment
            from MenuItemSpecificationGroup assignment
            where assignment.menuItemId = :itemId
              and assignment.specificationGroupId = :groupId
              and assignment.deletedAt is null
            """)
    Optional<MenuItemSpecificationGroup> findAccessibleByMenuItemIdAndGroupId(
            @Param("itemId") UUID itemId, @Param("groupId") UUID groupId);

    @Query("""
            select assignment
            from MenuItemSpecificationGroup assignment
            where assignment.menuItemId = :itemId
              and assignment.specificationGroupId = :groupId
            """)
    Optional<MenuItemSpecificationGroup> findAnyByMenuItemIdAndGroupId(
            @Param("itemId") UUID itemId, @Param("groupId") UUID groupId);
}
