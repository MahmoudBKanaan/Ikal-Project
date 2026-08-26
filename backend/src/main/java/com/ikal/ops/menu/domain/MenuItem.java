package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Brand-specific display of an optional reusable Product within a Menu (SKB v3 §19.6). */
@Entity
@Table(name = "menu_items")
public class MenuItem extends IkalScopedEntity {

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

    @Column(name = "menu_id", nullable = false, updatable = false)
    private UUID menuId;

    @Column(name = "menu_category_id", nullable = false)
    private UUID menuCategoryId;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "product_variant_id")
    private UUID productVariantId;

    @Column(name = "display_name_en", nullable = false, length = 255)
    private String displayNameEn;

    @Column(name = "display_name_ar", nullable = false, length = 255)
    private String displayNameAr;

    @Column(name = "description_en", nullable = false, columnDefinition = "TEXT")
    private String descriptionEn;

    @Column(name = "description_ar", nullable = false, columnDefinition = "TEXT")
    private String descriptionAr;

    @Column(name = "normalized_search_text", nullable = false, columnDefinition = "TEXT")
    private String normalizedSearchText;

    @Column(name = "image_file_id", length = 255)
    private String imageFileId;

    @Column(name = "calories_kcal")
    private Integer caloriesKcal;

    @Column(name = "estimated_prep_minutes", nullable = false)
    private Integer estimatedPrepMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "preparation_station", length = 50)
    private KitchenStationType preparationStation;

    @Column(name = "kitchen_routing_key", nullable = false, length = 50)
    private String kitchenRoutingKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private MenuItemStatus status;

    protected MenuItem() {
    }

    public MenuItem(
            UUID ikalCompanyId,
            UUID brandId,
            UUID menuId,
            UUID menuCategoryId,
            UUID productId,
            UUID productVariantId,
            String displayNameEn,
            String displayNameAr,
            String descriptionEn,
            String descriptionAr,
            String imageFileId,
            Integer estimatedPrepMinutes,
            KitchenStationType preparationStation,
            String kitchenRoutingKey) {
        super(ikalCompanyId);
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.menuId = Objects.requireNonNull(menuId, "menuId is required");
        this.menuCategoryId = Objects.requireNonNull(menuCategoryId, "menuCategoryId is required");
        this.productId = productId;
        this.productVariantId = productVariantId;
        this.displayNameEn = requireText(displayNameEn, "displayNameEn is required");
        this.displayNameAr = requireText(displayNameAr, "displayNameAr is required");
        this.descriptionEn = requireText(descriptionEn, "descriptionEn is required");
        this.descriptionAr = requireText(descriptionAr, "descriptionAr is required");
        refreshNormalizedSearchText();
        this.imageFileId = optionalText(imageFileId);
        this.estimatedPrepMinutes = requirePrepMinutes(estimatedPrepMinutes);
        this.preparationStation = preparationStation;
        this.kitchenRoutingKey = com.ikal.ops.kitchen.domain.Kitchen.normalizeRoutingKey(kitchenRoutingKey);
        status = MenuItemStatus.ACTIVE;
    }

    public MenuItem(UUID ikalCompanyId, UUID brandId, UUID menuId, UUID menuCategoryId,
            UUID productId, UUID productVariantId, String displayNameEn, String displayNameAr,
            String descriptionEn, String descriptionAr, String imageFileId,
            Integer estimatedPrepMinutes, KitchenStationType preparationStation) {
        this(ikalCompanyId, brandId, menuId, menuCategoryId, productId, productVariantId,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr, imageFileId,
                estimatedPrepMinutes, preparationStation, "GENERAL");
    }

    public MenuItem(
            UUID ikalCompanyId,
            UUID brandId,
            UUID menuId,
            UUID menuCategoryId,
            UUID productId,
            String displayNameEn,
            String displayNameAr,
            String descriptionEn,
            String descriptionAr,
            String imageFileId,
            Integer estimatedPrepMinutes,
            KitchenStationType preparationStation,
            String kitchenRoutingKey) {
        this(ikalCompanyId, brandId, menuId, menuCategoryId, productId, null,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, estimatedPrepMinutes, preparationStation, kitchenRoutingKey);
    }

    public MenuItem(UUID ikalCompanyId, UUID brandId, UUID menuId, UUID menuCategoryId,
            UUID productId, String displayNameEn, String displayNameAr, String descriptionEn,
            String descriptionAr, String imageFileId, Integer estimatedPrepMinutes,
            KitchenStationType preparationStation) {
        this(ikalCompanyId, brandId, menuId, menuCategoryId, productId, null,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, estimatedPrepMinutes, preparationStation, "GENERAL");
    }

    public void updateDisplay(
            String displayNameEn,
            String displayNameAr,
            String descriptionEn,
            String descriptionAr,
            String imageFileId) {
        this.displayNameEn = requireText(displayNameEn, "displayNameEn is required");
        this.displayNameAr = requireText(displayNameAr, "displayNameAr is required");
        this.descriptionEn = requireText(descriptionEn, "descriptionEn is required");
        this.descriptionAr = requireText(descriptionAr, "descriptionAr is required");
        refreshNormalizedSearchText();
        this.imageFileId = optionalText(imageFileId);
    }

    public void moveToCategory(UUID menuCategoryId) {
        this.menuCategoryId = Objects.requireNonNull(menuCategoryId, "menuCategoryId is required");
    }

    public void assignProduct(UUID productId) {
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.productVariantId = null;
    }

    public void assignProductVariant(UUID productId, UUID productVariantId) {
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.productVariantId = Objects.requireNonNull(
                productVariantId, "productVariantId is required");
    }

    public void clearProduct() {
        productId = null;
        productVariantId = null;
    }

    public void updatePreparation(Integer estimatedPrepMinutes, KitchenStationType preparationStation) {
        this.estimatedPrepMinutes = requirePrepMinutes(estimatedPrepMinutes);
        this.preparationStation = preparationStation;
    }

    public void updateNutrition(Integer caloriesKcal) {
        if (caloriesKcal != null && caloriesKcal < 0) {
            throw new IllegalArgumentException("caloriesKcal must be zero or greater");
        }
        this.caloriesKcal = caloriesKcal;
    }

    public void activate() {
        changeStatus(MenuItemStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(MenuItemStatus.INACTIVE, reason);
    }

    public void changeStatus(MenuItemStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == MenuItemStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Menu item cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getBrandId() {
        return brandId;
    }

    public UUID getMenuId() {
        return menuId;
    }

    public UUID getMenuCategoryId() {
        return menuCategoryId;
    }

    public UUID getProductId() {
        return productId;
    }

    public void changeKitchenRoutingKey(String kitchenRoutingKey) {
        this.kitchenRoutingKey = com.ikal.ops.kitchen.domain.Kitchen.normalizeRoutingKey(kitchenRoutingKey);
    }

    public UUID getProductVariantId() {
        return productVariantId;
    }

    public String getDisplayNameEn() {
        return displayNameEn;
    }

    public String getDisplayNameAr() {
        return displayNameAr;
    }

    public String getDescriptionEn() {
        return descriptionEn;
    }

    public String getDescriptionAr() {
        return descriptionAr;
    }

    public String getNormalizedSearchText() {
        return normalizedSearchText;
    }

    public String getImageFileId() {
        return imageFileId;
    }

    public Integer getCaloriesKcal() {
        return caloriesKcal;
    }

    public Integer getEstimatedPrepMinutes() {
        return estimatedPrepMinutes;
    }

    public KitchenStationType getPreparationStation() {
        return preparationStation;
    }

    public String getKitchenRoutingKey() { return kitchenRoutingKey; }

    public MenuItemStatus getStatus() {
        return status;
    }

    public void refreshNormalizedSearchText() {
        normalizedSearchText = ArabicSearchNormalizer.normalizeForSearch(
                displayNameAr + " " + displayNameEn + " " + descriptionAr + " " + descriptionEn);
    }

    private static Integer requirePrepMinutes(Integer value) {
        if (value == null) {
            throw new NullPointerException("estimatedPrepMinutes is required");
        }
        if (value < 0) {
            throw new IllegalArgumentException("estimatedPrepMinutes must be non-negative");
        }
        return value;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
