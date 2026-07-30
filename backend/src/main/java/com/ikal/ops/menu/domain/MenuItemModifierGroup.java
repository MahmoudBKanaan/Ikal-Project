package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Objects;
import java.util.UUID;

/** Ordered explicit association between a menu item and a reusable modifier group. */
@Entity
@Table(
        name = "menu_item_modifier_groups",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_menu_item_modifier_groups_item_group",
                columnNames = {"menu_item_id", "modifier_group_id"}))
public class MenuItemModifierGroup extends BaseEntity {

    @Column(name = "menu_item_id", nullable = false, updatable = false)
    private UUID menuItemId;

    @Column(name = "modifier_group_id", nullable = false, updatable = false)
    private UUID modifierGroupId;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    protected MenuItemModifierGroup() {
    }

    public MenuItemModifierGroup(UUID menuItemId, UUID modifierGroupId, Integer sortOrder) {
        this.menuItemId = Objects.requireNonNull(menuItemId, "menuItemId is required");
        this.modifierGroupId = Objects.requireNonNull(
                modifierGroupId, "modifierGroupId is required");
        this.sortOrder = requireSortOrder(sortOrder);
    }

    public void changeSortOrder(Integer sortOrder) {
        this.sortOrder = requireSortOrder(sortOrder);
    }

    public UUID getMenuItemId() {
        return menuItemId;
    }

    public UUID getModifierGroupId() {
        return modifierGroupId;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    private static Integer requireSortOrder(Integer value) {
        Objects.requireNonNull(value, "sortOrder is required");
        if (value < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        return value;
    }
}
