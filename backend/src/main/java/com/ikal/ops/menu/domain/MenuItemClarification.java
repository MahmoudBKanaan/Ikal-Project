package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Explicit admin clarification between two menu items; never performs an automatic merge. */
@Entity
@Table(
        name = "menu_item_clarifications",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_menu_item_clarifications_source_target",
                columnNames = {"source_menu_item_id", "target_menu_item_id"}))
public class MenuItemClarification extends BaseEntity {

    @Column(name = "source_menu_item_id", nullable = false, updatable = false)
    private UUID sourceMenuItemId;

    @Column(name = "target_menu_item_id", nullable = false, updatable = false)
    private UUID targetMenuItemId;

    @Column(name = "source_product_variant_id")
    private UUID sourceProductVariantId;

    @Column(name = "target_product_variant_id")
    private UUID targetProductVariantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "clarification_type", nullable = false, length = 50)
    private MenuItemClarificationType clarificationType;

    @Column(name = "reason", nullable = false, length = 1000)
    private String reason;

    protected MenuItemClarification() {
    }

    public MenuItemClarification(
            UUID sourceMenuItemId,
            UUID targetMenuItemId,
            UUID sourceProductVariantId,
            UUID targetProductVariantId,
            MenuItemClarificationType clarificationType,
            String reason) {
        this.sourceMenuItemId = Objects.requireNonNull(
                sourceMenuItemId, "sourceMenuItemId is required");
        this.targetMenuItemId = Objects.requireNonNull(
                targetMenuItemId, "targetMenuItemId is required");
        if (sourceMenuItemId.equals(targetMenuItemId)) {
            throw new IllegalArgumentException("a menu item cannot clarify itself");
        }
        changeClarification(
                sourceProductVariantId,
                targetProductVariantId,
                clarificationType,
                reason);
    }

    public void changeClarification(
            UUID sourceProductVariantId,
            UUID targetProductVariantId,
            MenuItemClarificationType clarificationType,
            String reason) {
        MenuItemClarificationType requiredType = Objects.requireNonNull(
                clarificationType, "clarificationType is required");
        if (requiredType == MenuItemClarificationType.SEPARATE_SKU) {
            Objects.requireNonNull(
                    sourceProductVariantId,
                    "sourceProductVariantId is required for SEPARATE_SKU");
            Objects.requireNonNull(
                    targetProductVariantId,
                    "targetProductVariantId is required for SEPARATE_SKU");
            if (sourceProductVariantId.equals(targetProductVariantId)) {
                throw new IllegalArgumentException("separate SKU variants must differ");
            }
        }
        this.sourceProductVariantId = sourceProductVariantId;
        this.targetProductVariantId = targetProductVariantId;
        this.clarificationType = requiredType;
        this.reason = requireText(reason, "reason is required");
    }

    public UUID getSourceMenuItemId() {
        return sourceMenuItemId;
    }

    public UUID getTargetMenuItemId() {
        return targetMenuItemId;
    }

    public UUID getSourceProductVariantId() {
        return sourceProductVariantId;
    }

    public UUID getTargetProductVariantId() {
        return targetProductVariantId;
    }

    public MenuItemClarificationType getClarificationType() {
        return clarificationType;
    }

    public String getReason() {
        return reason;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
