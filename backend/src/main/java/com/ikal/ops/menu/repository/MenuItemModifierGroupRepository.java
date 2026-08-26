package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuItemModifierGroupRepository
        extends JpaRepository<MenuItemModifierGroup, UUID> {

    @Query("""
            select link from MenuItemModifierGroup link
            where link.id = :id and link.deletedAt is null
            """)
    Optional<MenuItemModifierGroup> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select link
            from MenuItemModifierGroup link
            where link.menuItemId = :menuItemId
              and link.deletedAt is null
            order by link.sortOrder asc, link.id asc
            """)
    List<MenuItemModifierGroup> findAccessibleByMenuItemId(
            @Param("menuItemId") UUID menuItemId);

    @Query("""
            select link from MenuItemModifierGroup link
            where link.menuItemId in :menuItemIds
              and link.deletedAt is null
            order by link.menuItemId asc, link.sortOrder asc, link.id asc
            """)
    List<MenuItemModifierGroup> findAccessibleByMenuItemIds(
            @Param("menuItemIds") Collection<UUID> menuItemIds);

    @Query("""
            select link
            from MenuItemModifierGroup link
            where link.menuItemId = :menuItemId
              and link.modifierGroupId = :modifierGroupId
              and link.deletedAt is null
            """)
    Optional<MenuItemModifierGroup> findAccessibleByMenuItemIdAndModifierGroupId(
            @Param("menuItemId") UUID menuItemId,
            @Param("modifierGroupId") UUID modifierGroupId);

    @Query("""
            select link
            from MenuItemModifierGroup link
            where link.menuItemId = :menuItemId
              and link.modifierGroupId = :modifierGroupId
            """)
    Optional<MenuItemModifierGroup> findAnyByMenuItemIdAndModifierGroupId(
            @Param("menuItemId") UUID menuItemId,
            @Param("modifierGroupId") UUID modifierGroupId);
}
