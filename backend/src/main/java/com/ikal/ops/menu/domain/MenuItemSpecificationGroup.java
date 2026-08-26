package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "menu_item_specification_groups")
public class MenuItemSpecificationGroup extends BaseEntity {

    @Column(name = "menu_item_id", nullable = false, updatable = false)
    private UUID menuItemId;

    @Column(name = "specification_group_id", nullable = false, updatable = false)
    private UUID specificationGroupId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected MenuItemSpecificationGroup() {}

    public MenuItemSpecificationGroup(UUID menuItemId, UUID specificationGroupId, int sortOrder) {
        this.menuItemId = Objects.requireNonNull(menuItemId, "menuItemId is required");
        this.specificationGroupId = Objects.requireNonNull(specificationGroupId, "specificationGroupId is required");
        changeSortOrder(sortOrder);
    }

    public void changeSortOrder(int sortOrder) {
        if (sortOrder < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        this.sortOrder = sortOrder;
    }

    public UUID getMenuItemId() {
        return menuItemId;
    }

    public UUID getSpecificationGroupId() {
        return specificationGroupId;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
