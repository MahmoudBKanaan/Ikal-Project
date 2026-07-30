package com.ikal.ops.content.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.net.URI;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Bilingual public banner optionally scoped to one Brand (SKB v3 section 23.3). */
@Entity
@Table(name = "banners")
public class Banner extends BaseEntity {

    @Column(name = "brand_id")
    private UUID brandId;

    @Column(name = "title_en", nullable = false, length = 255)
    private String titleEn;

    @Column(name = "title_ar", nullable = false, length = 255)
    private String titleAr;

    @Column(name = "image_file_id", nullable = false, length = 255)
    private String imageFileId;

    @Column(name = "target_url", length = 2048)
    private String targetUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BannerStatus status;

    protected Banner() {
    }

    public Banner(
            UUID brandId,
            String titleEn,
            String titleAr,
            String imageFileId,
            String targetUrl) {
        this.brandId = brandId;
        this.titleEn = requirePlainText(titleEn, "titleEn is required", 255);
        this.titleAr = requirePlainText(titleAr, "titleAr is required", 255);
        this.imageFileId = requirePlainText(imageFileId, "imageFileId is required", 255);
        this.targetUrl = validateTargetUrl(targetUrl);
        this.status = BannerStatus.ACTIVE;
    }

    public void update(
            UUID brandId,
            String titleEn,
            String titleAr,
            String imageFileId,
            String targetUrl) {
        String updatedTitleEn = requirePlainText(titleEn, "titleEn is required", 255);
        String updatedTitleAr = requirePlainText(titleAr, "titleAr is required", 255);
        String updatedImageFileId = requirePlainText(imageFileId, "imageFileId is required", 255);
        String updatedTargetUrl = validateTargetUrl(targetUrl);
        this.brandId = brandId;
        this.titleEn = updatedTitleEn;
        this.titleAr = updatedTitleAr;
        this.imageFileId = updatedImageFileId;
        this.targetUrl = updatedTargetUrl;
    }

    public void activate() {
        changeStatus(BannerStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(BannerStatus.INACTIVE, reason);
    }

    public void changeStatus(BannerStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == BannerStatus.INACTIVE) {
            requirePlainText(reason, "reason is required", 500);
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Banner cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getBrandId() {
        return brandId;
    }

    public String getTitleEn() {
        return titleEn;
    }

    public String getTitleAr() {
        return titleAr;
    }

    public String getImageFileId() {
        return imageFileId;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public BannerStatus getStatus() {
        return status;
    }

    private static String validateTargetUrl(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String target = value.trim();
        if (target.length() > 2048 || DangerousHtmlDetection.containsDangerousHtml(target)) {
            throw new IllegalArgumentException("targetUrl is invalid");
        }
        try {
            URI uri = URI.create(target);
            if (uri.isAbsolute()) {
                String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
                if ((!scheme.equals("http") && !scheme.equals("https")) || uri.getHost() == null) {
                    throw new IllegalArgumentException("targetUrl is invalid");
                }
            } else if (!target.startsWith("/") || target.startsWith("//")) {
                throw new IllegalArgumentException("targetUrl is invalid");
            }
            return target;
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("targetUrl is invalid", exception);
        }
    }

    private static String requirePlainText(String value, String requiredMessage, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(requiredMessage);
        }
        String text = value.trim();
        if (text.length() > maxLength
                || text.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(text)) {
            throw new IllegalArgumentException(requiredMessage.replace(" is required", " is invalid"));
        }
        return text;
    }
}
