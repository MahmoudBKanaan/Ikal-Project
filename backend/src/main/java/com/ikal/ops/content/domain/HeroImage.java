package com.ikal.ops.content.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.content.service.HeroImageDimensions;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.util.StringUtils;

/** One ordered image in a brand-owned home hero carousel. */
@Entity
@Table(name = "hero_images")
public class HeroImage extends BaseEntity {
    @Column(name = "brand_id", nullable = false)
    private UUID brandId;

    @Column(name = "file_asset_id")
    private UUID fileAssetId;

    @Column(name = "seeded_source_path", length = 1024)
    private String seededSourcePath;

    @Column(name = "alt_text_en", nullable = false, length = 255)
    private String altTextEn;

    @Column(name = "alt_text_ar", nullable = false, length = 255)
    private String altTextAr;

    @Column(name = "sort_order", nullable = false)
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int sortOrder;

    @Column(name = "pixel_width", nullable = false)
    private int pixelWidth;

    @Column(name = "pixel_height", nullable = false)
    private int pixelHeight;

    protected HeroImage() {
    }

    public HeroImage(UUID brandId, UUID fileAssetId, String altTextEn, String altTextAr,
            int sortOrder, HeroImageDimensions dimensions, UUID actorUserId) {
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.fileAssetId = Objects.requireNonNull(fileAssetId, "fileAssetId is required");
        this.seededSourcePath = null;
        this.altTextEn = requirePlainText(altTextEn, "altTextEn");
        this.altTextAr = requirePlainText(altTextAr, "altTextAr");
        changeSortOrder(sortOrder);
        HeroImageDimensions value = Objects.requireNonNull(dimensions, "dimensions are required");
        value.requireCurrentAspectRatio();
        this.pixelWidth = value.width();
        this.pixelHeight = value.height();
        markCreated(Objects.requireNonNull(actorUserId, "actorUserId is required"));
    }

    public void changeSortOrder(int value) {
        if (value < 0 || value > 9) throw new IllegalArgumentException("sortOrder must be 0-9");
        this.sortOrder = value;
    }

    public UUID getBrandId() { return brandId; }
    public UUID getFileAssetId() { return fileAssetId; }
    public String getSeededSourcePath() { return seededSourcePath; }
    public String getAltTextEn() { return altTextEn; }
    public String getAltTextAr() { return altTextAr; }
    public int getSortOrder() { return sortOrder; }
    public int getPixelWidth() { return pixelWidth; }
    public int getPixelHeight() { return pixelHeight; }

    private static String requirePlainText(String value, String field) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        String text = value.trim();
        if (text.length() > 255 || text.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(text)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return text;
    }
}
