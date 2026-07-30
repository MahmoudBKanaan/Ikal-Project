package com.ikal.ops.notification.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** Bilingual notification delivery template defined by SKB v3 section 26.2. */
@Entity
@Table(name = "notification_templates", uniqueConstraints = @UniqueConstraint(
        name = "uk_notification_templates_code", columnNames = "code"))
public class NotificationTemplate extends BaseEntity {
    private static final Pattern CODE = Pattern.compile("[A-Z][A-Z0-9_]{0,99}");

    @Column(name = "code", nullable = false, updatable = false, length = 100)
    private String code;

    @Column(name = "title_en", nullable = false, length = 255)
    private String titleEn;

    @Column(name = "title_ar", nullable = false, length = 255)
    private String titleAr;

    @Column(name = "body_en", nullable = false, columnDefinition = "TEXT")
    private String bodyEn;

    @Column(name = "body_ar", nullable = false, columnDefinition = "TEXT")
    private String bodyAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 30)
    private NotificationChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TemplateStatus status;

    protected NotificationTemplate() {
    }

    public NotificationTemplate(String code, String titleEn, String titleAr,
            String bodyEn, String bodyAr, NotificationChannel channel) {
        this.code = requireCode(code);
        updateContent(titleEn, titleAr, bodyEn, bodyAr);
        this.channel = Objects.requireNonNull(channel, "channel is required");
        this.status = TemplateStatus.ACTIVE;
    }

    public void updateContent(String titleEn, String titleAr, String bodyEn, String bodyAr) {
        String validTitleEn = requireText(titleEn, "titleEn", 255);
        String validTitleAr = requireText(titleAr, "titleAr", 255);
        String validBodyEn = requireText(bodyEn, "bodyEn", 10000);
        String validBodyAr = requireText(bodyAr, "bodyAr", 10000);
        this.titleEn = validTitleEn;
        this.titleAr = validTitleAr;
        this.bodyEn = validBodyEn;
        this.bodyAr = validBodyAr;
    }

    public void changeChannel(NotificationChannel channel) {
        this.channel = Objects.requireNonNull(channel, "channel is required");
    }

    public void activate() { status = TemplateStatus.ACTIVE; }
    public void deactivate() { status = TemplateStatus.INACTIVE; }

    public String getCode() { return code; }
    public String getTitleEn() { return titleEn; }
    public String getTitleAr() { return titleAr; }
    public String getBodyEn() { return bodyEn; }
    public String getBodyAr() { return bodyAr; }
    public NotificationChannel getChannel() { return channel; }
    public TemplateStatus getStatus() { return status; }

    private static String requireCode(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("code is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!CODE.matcher(normalized).matches()) {
            throw new IllegalArgumentException("code is invalid");
        }
        return normalized;
    }

    private static String requireText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maximumLength
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
