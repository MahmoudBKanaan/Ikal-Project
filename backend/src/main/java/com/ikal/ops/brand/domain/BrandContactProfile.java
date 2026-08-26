package com.ikal.ops.brand.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.net.URI;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** Brand-owned public contact destinations used by mobile and public clients. */
@Entity
@Table(name = "brand_contact_profiles")
public class BrandContactProfile extends IkalScopedEntity {

    private static final Pattern SAUDI_PHONE = Pattern.compile("^\\+966[1-9][0-9]{8}$");
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,24}$");
    private static final Set<String> MAPS_HOSTS = Set.of(
            "www.google.com", "maps.google.com", "maps.app.goo.gl");
    private static final Set<String> INSTAGRAM_HOSTS = Set.of("instagram.com", "www.instagram.com");
    private static final Set<String> TIKTOK_HOSTS = Set.of("tiktok.com", "www.tiktok.com", "vm.tiktok.com");
    private static final Set<String> SNAPCHAT_HOSTS = Set.of("snapchat.com", "www.snapchat.com");
    private static final Set<String> WHATSAPP_HOSTS = Set.of("wa.me", "api.whatsapp.com");

    @Column(name = "brand_id", nullable = false)
    private UUID brandId;

    @Column(name = "phone", length = 16)
    private String phone;

    @Column(name = "email", length = 254)
    private String email;

    @Column(name = "google_maps_url", length = 1024)
    private String googleMapsUrl;

    @Column(name = "instagram_url", length = 1024)
    private String instagramUrl;

    @Column(name = "tiktok_url", length = 1024)
    private String tiktokUrl;

    @Column(name = "snapchat_url", length = 1024)
    private String snapchatUrl;

    @Column(name = "image_url", length = 1024)
    private String imageUrl;

    @Column(name = "whatsapp_url", length = 1024)
    private String whatsappUrl;

    protected BrandContactProfile() {
    }

    public BrandContactProfile(
            UUID ikalCompanyId,
            UUID brandId,
            String phone,
            String email,
            String googleMapsUrl,
            String instagramUrl,
            String tiktokUrl,
            String snapchatUrl,
            String imageUrl,
            String whatsappUrl,
            UUID actorUserId) {
        super(ikalCompanyId);
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        replace(phone, email, googleMapsUrl, instagramUrl, tiktokUrl, snapchatUrl, imageUrl, whatsappUrl);
        markCreated(Objects.requireNonNull(actorUserId, "actorUserId is required"));
    }

    public BrandContactProfile(
            UUID ikalCompanyId,
            UUID brandId,
            String phone,
            String email,
            String googleMapsUrl,
            String instagramUrl,
            String tiktokUrl,
            String snapchatUrl,
            UUID actorUserId) {
        this(ikalCompanyId, brandId, phone, email, googleMapsUrl, instagramUrl,
                tiktokUrl, snapchatUrl, null, null, actorUserId);
    }

    public void replace(
            String phone,
            String email,
            String googleMapsUrl,
            String instagramUrl,
            String tiktokUrl,
            String snapchatUrl,
            String imageUrl,
            String whatsappUrl) {
        this.phone = optionalSaudiPhone(phone);
        this.email = optionalEmail(email);
        this.googleMapsUrl = optionalHttpsUrl(googleMapsUrl, "googleMapsUrl", MAPS_HOSTS, true);
        this.instagramUrl = optionalHttpsUrl(instagramUrl, "instagramUrl", INSTAGRAM_HOSTS, false);
        this.tiktokUrl = optionalHttpsUrl(tiktokUrl, "tiktokUrl", TIKTOK_HOSTS, false);
        this.snapchatUrl = optionalHttpsUrl(snapchatUrl, "snapchatUrl", SNAPCHAT_HOSTS, false);
        this.imageUrl = optionalBrandImageUrl(imageUrl);
        this.whatsappUrl = optionalHttpsUrl(whatsappUrl, "whatsappUrl", WHATSAPP_HOSTS, false);
    }

    public void replace(
            String phone,
            String email,
            String googleMapsUrl,
            String instagramUrl,
            String tiktokUrl,
            String snapchatUrl) {
        replace(phone, email, googleMapsUrl, instagramUrl, tiktokUrl, snapchatUrl,
                imageUrl, whatsappUrl);
    }

    public UUID getBrandId() {
        return brandId;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getGoogleMapsUrl() {
        return googleMapsUrl;
    }

    public String getInstagramUrl() {
        return instagramUrl;
    }

    public String getTiktokUrl() {
        return tiktokUrl;
    }

    public String getSnapchatUrl() {
        return snapchatUrl;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getWhatsappUrl() {
        return whatsappUrl;
    }

    private static String optionalSaudiPhone(String value) {
        return StringUtils.hasText(value) ? requireSaudiPhone(value) : null;
    }

    private static String optionalEmail(String value) {
        return StringUtils.hasText(value) ? requireEmail(value) : null;
    }

    private static String optionalHttpsUrl(
            String value, String field, Set<String> allowedHosts, boolean mapsPath) {
        return StringUtils.hasText(value) ? requireHttpsUrl(value, field, allowedHosts, mapsPath) : null;
    }

    private static String optionalBrandImageUrl(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String text = value.trim();
        if (text.matches("^/catalog/v1/brands/[a-z0-9_-]+\\.webp$") || text.startsWith("https://")) {
            return text;
        }
        throw new IllegalArgumentException("imageUrl must be a versioned catalog path or https URL");
    }

    private static String requireSaudiPhone(String value) {
        String phone = requireText(value, "phone");
        if (!SAUDI_PHONE.matcher(phone).matches()) {
            throw new IllegalArgumentException("phone must be a Saudi E.164 number");
        }
        return phone;
    }

    private static String requireEmail(String value) {
        String email = requireText(value, "email").toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("email is invalid");
        }
        return email;
    }

    private static String requireHttpsUrl(
            String value, String field, Set<String> allowedHosts, boolean mapsPath) {
        String text = requireText(value, field);
        if (text.length() > 1024) {
            throw new IllegalArgumentException(field + " is too long");
        }
        URI uri;
        try {
            uri = URI.create(text);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(field + " must be an https URL");
        }
        if (uri.getScheme() == null || !"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException(field + " must be an https URL");
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (!allowedHosts.contains(host)) {
            throw new IllegalArgumentException(field + " host is not allowed");
        }
        String path = uri.getPath() == null ? "" : uri.getPath();
        if (mapsPath && host.endsWith("google.com") && !path.startsWith("/maps")) {
            throw new IllegalArgumentException(field + " must point to a Google Maps page");
        }
        return text;
    }

    private static String requireText(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }
}
