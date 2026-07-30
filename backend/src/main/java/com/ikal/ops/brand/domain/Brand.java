package com.ikal.ops.brand.domain;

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

/**
 * Commercial brand identity (SKB v3 §18.3). Not a legal entity.
 *
 * <p><strong>Ensure a brand can exist without legal entity data.</strong> {@code legalEntityId}
 * starts null; create/activate do not require LE. <strong>Ensure one legal entity can own multiple
 * brands</strong> when linked (non-unique FK). Brands are seed / data only; never hard-coded.
 */
@Entity
@Table(name = "brands")
public class Brand extends IkalScopedEntity {

    /**
     * Optional legal entity for this brand (SKB §1.3 / §18.3).
     *
     * <p><strong>Ensure a brand can exist without legal entity data.</strong> Nullable
     * (V27); ordinary brand flows leave this null. When set, non-unique so one LE may own many
     * brands.
     */
    @Column(name = "legal_entity_id", nullable = true)
    private UUID legalEntityId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    /**
     * SKB §8.6 normalized search key (not for display).
     *
     * <p><strong>Add normalized search columns where SKB v3 requires Arabic search.</strong>
     */
    @Column(name = "normalized_search_text")
    private String normalizedSearchText;

    @Column(name = "brand_code", nullable = false, unique = true, length = 50)
    private String brandCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "brand_type", nullable = false, length = 50)
    private BrandType brandType;

    @Enumerated(EnumType.STRING)
    @Column(name = "positioning", length = 50)
    private BrandPositioning positioning;

    @Column(name = "description_en")
    private String descriptionEn;

    @Column(name = "description_ar")
    private String descriptionAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BrandStatus status;

    protected Brand() {
    }

    /**
     * Creates an active brand with no legal entity data (SKB §18.3).
     *
     * <p><strong>Ensure a brand can exist without legal entity data.</strong> {@code
     * legalEntityId} remains {@code null} until {@link #assignLegalEntity(UUID)} is used.
     */
    public Brand(UUID ikalCompanyId, String nameEn, String nameAr, String brandCode, BrandType brandType) {
        super(ikalCompanyId);
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.brandCode = requireText(brandCode, "brandCode is required");
        this.brandType = Objects.requireNonNull(brandType, "brandType is required");
        this.status = BrandStatus.ACTIVE;
        // Ensure a brand can exist without legal entity data — no LE assigned at construction.
        this.legalEntityId = null;
        refreshNormalizedSearchText();
    }

    public void activate() {
        changeStatus(BrandStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(BrandStatus.INACTIVE, reason);
    }

    public void changeStatus(BrandStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == BrandStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Brand cannot transition from " + status + " to " + target);
        }
        this.status = target;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        refreshNormalizedSearchText();
    }

    /**
     * Recomputes {@code normalized_search_text} from bilingual names (search only).
     */
    public void refreshNormalizedSearchText() {
        this.normalizedSearchText = ArabicSearchNormalizer.normalizeBilingualName(nameAr, nameEn);
    }

    public void changePositioning(BrandPositioning positioning) {
        this.positioning = positioning;
    }

    public void changeBrandType(BrandType brandType) {
        this.brandType = Objects.requireNonNull(brandType, "brandType is required");
    }

    public void updateDescription(String descriptionEn, String descriptionAr) {
        this.descriptionEn = optionalText(descriptionEn);
        this.descriptionAr = optionalText(descriptionAr);
    }

    /**
     * Links this brand to a legal entity when tax/accounting data is needed (SKB §18.3).
     *
     * <p><strong>Ensure one legal entity can own multiple brands.</strong> Does not enforce 1:1
     * ownership and does not imply brand == legal entity. Pass {@code null} to clear.
     */
    public void assignLegalEntity(UUID legalEntityId) {
        this.legalEntityId = legalEntityId;
    }

    /**
     * Removes the optional legal-entity link.
     *
     * <p><strong>Ensure a brand can exist without legal entity data</strong> after unlink.
     */
    public void clearLegalEntity() {
        this.legalEntityId = null;
    }

    /**
     * Returns {@code true} when this brand is currently linked to a legal entity.
     */
    public boolean isLinkedToLegalEntity() {
        return legalEntityId != null;
    }

    /**
     * Returns {@code true} when the brand has no legal entity data (null {@code legal_entity_id}).
     *
     * <p><strong>Ensure a brand can exist without legal entity data.</strong>
     */
    public boolean hasNoLegalEntityData() {
        return legalEntityId == null;
    }

    public boolean belongsToLegalEntity(UUID legalEntityId) {
        return this.legalEntityId != null && this.legalEntityId.equals(legalEntityId);
    }

    public UUID getLegalEntityId() {
        return legalEntityId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getNormalizedSearchText() {
        return normalizedSearchText;
    }

    public String getBrandCode() {
        return brandCode;
    }

    public BrandType getBrandType() {
        return brandType;
    }

    public BrandPositioning getPositioning() {
        return positioning;
    }

    public String getDescriptionEn() {
        return descriptionEn;
    }

    public String getDescriptionAr() {
        return descriptionAr;
    }

    public BrandStatus getStatus() {
        return status;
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
