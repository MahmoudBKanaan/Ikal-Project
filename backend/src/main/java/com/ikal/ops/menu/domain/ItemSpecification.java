package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Customer-selectable product characteristic belonging to one menu item. */
@Entity
@Table(name = "item_specifications")
public class ItemSpecification extends BaseEntity {

    @Column(name = "menu_item_id", nullable = false, updatable = false)
    private UUID menuItemId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 50)
    private SpecificationType type;

    @Column(name = "required", nullable = false)
    private boolean required;

    protected ItemSpecification() {
    }

    public ItemSpecification(
            UUID menuItemId,
            String nameEn,
            String nameAr,
            SpecificationType type,
            boolean required) {
        this.menuItemId = Objects.requireNonNull(menuItemId, "menuItemId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.required = required;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changeType(SpecificationType type) {
        this.type = Objects.requireNonNull(type, "type is required");
    }

    public void changeRequired(boolean required) {
        this.required = required;
    }

    public UUID getMenuItemId() {
        return menuItemId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public SpecificationType getType() {
        return type;
    }

    public boolean isRequired() {
        return required;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
