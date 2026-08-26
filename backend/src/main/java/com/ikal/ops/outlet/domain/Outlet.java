package com.ikal.ops.outlet.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/**
 * Physical branch / operating location (SKB v3 §18.4).
 *
 * <p>Lives under {@code com.ikal.ops.outlet}, not {@code organization}.
 *
 * <p><strong>Ensure an outlet can exist without legal entity data.</strong> {@code legalEntityId}
 * starts null; create/activate do not require LE. {@code brandId} remains required. Column made
 * nullable in V27 (V23 was {@code NOT NULL}).
 */
@Entity
@Table(name = "outlets")
public class Outlet extends IkalScopedEntity {

    /**
     * Optional legal entity (SKB §18.4).
     *
     * <p><strong>Ensure an outlet can exist without legal entity data.</strong> Never required for
     * create/activate/location updates. JPA {@code nullable = true} matches PostgreSQL after V27.
     */
    @Column(name = "legal_entity_id", nullable = true)
    private UUID legalEntityId;

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "outlet_type", nullable = false, length = 50)
    private OutletType outletType;

    @Column(name = "address_en")
    private String addressEn;

    @Column(name = "address_ar")
    private String addressAr;

    @Column(name = "city", length = 120)
    private String city;

    @Column(name = "city_id")
    private UUID cityId;

    @Column(name = "neighborhood_id")
    private UUID neighborhoodId;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private OutletStatus status;

    @Column(name = "is_default", nullable = false)
    private boolean defaultOutlet;

    protected Outlet() {
    }

    /**
     * Creates an active outlet with no legal entity data (SKB §18.4).
     *
     * <p><strong>Ensure an outlet can exist without legal entity data.</strong> {@code
     * legalEntityId} remains {@code null} until {@link #linkLegalEntity(UUID)} is used. Brand is
     * required.
     */
    public Outlet(
            UUID ikalCompanyId,
            UUID brandId,
            String nameEn,
            String nameAr,
            OutletType outletType) {
        super(ikalCompanyId);
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.outletType = Objects.requireNonNull(outletType, "outletType is required");
        this.status = OutletStatus.ACTIVE;
        this.defaultOutlet = false;
        // Ensure an outlet can exist without legal entity data — no LE assigned at construction.
        this.legalEntityId = null;
    }

    public void activate() {
        changeStatus(OutletStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(OutletStatus.INACTIVE, reason);
    }

    public void changeStatus(OutletStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == OutletStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Outlet cannot transition from " + status + " to " + target);
        }
        this.status = target;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changeOutletType(OutletType outletType) {
        this.outletType = Objects.requireNonNull(outletType, "outletType is required");
    }

    public void linkLegalEntity(UUID legalEntityId) {
        this.legalEntityId = legalEntityId;
    }

    /**
     * Removes the optional legal-entity link.
     *
     * <p><strong>Ensure an outlet can exist without legal entity data</strong> after unlink.
     */
    public void unlinkLegalEntity() {
        this.legalEntityId = null;
    }

    public void updateLocation(
            String city,
            String addressEn,
            String addressAr,
            BigDecimal latitude,
            BigDecimal longitude) {
        this.city = optionalText(city);
        this.addressEn = optionalText(addressEn);
        this.addressAr = optionalText(addressAr);
        this.latitude = validateLatitude(latitude);
        this.longitude = validateLongitude(longitude);
    }

    public void updateCanonicalLocation(
            UUID cityId, UUID neighborhoodId, String addressEn, String addressAr,
            BigDecimal latitude, BigDecimal longitude) {
        this.city = null;
        this.cityId = Objects.requireNonNull(cityId, "cityId is required");
        this.neighborhoodId = neighborhoodId;
        this.addressEn = optionalText(addressEn);
        this.addressAr = optionalText(addressAr);
        this.latitude = validateLatitude(latitude);
        this.longitude = validateLongitude(longitude);
    }

    public boolean belongsToBrand(UUID brandId) {
        return this.brandId != null && this.brandId.equals(brandId);
    }

    public boolean belongsToLegalEntity(UUID legalEntityId) {
        return this.legalEntityId != null && this.legalEntityId.equals(legalEntityId);
    }

    public void makeDefault() {
        this.defaultOutlet = true;
    }

    public void clearDefault() {
        this.defaultOutlet = false;
    }

    public boolean isDefaultOutlet() {
        return defaultOutlet;
    }

    /**
     * Returns {@code true} when the outlet has no legal entity data (null {@code legal_entity_id}).
     *
     * <p><strong>Ensure an outlet can exist without legal entity data.</strong>
     */
    public boolean hasNoLegalEntityData() {
        return legalEntityId == null;
    }

    public UUID getLegalEntityId() {
        return legalEntityId;
    }

    public UUID getBrandId() {
        return brandId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public OutletType getOutletType() {
        return outletType;
    }

    public String getAddressEn() {
        return addressEn;
    }

    public String getAddressAr() {
        return addressAr;
    }

    public String getCity() {
        return city;
    }

    public UUID getCityId() { return cityId; }

    public UUID getNeighborhoodId() { return neighborhoodId; }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public OutletStatus getStatus() {
        return status;
    }

    private static BigDecimal validateLatitude(BigDecimal latitude) {
        if (latitude == null) {
            return null;
        }
        if (latitude.compareTo(BigDecimal.valueOf(-90)) < 0 || latitude.compareTo(BigDecimal.valueOf(90)) > 0) {
            throw new IllegalArgumentException("latitude must be between -90 and 90");
        }
        return latitude;
    }

    private static BigDecimal validateLongitude(BigDecimal longitude) {
        if (longitude == null) {
            return null;
        }
        if (longitude.compareTo(BigDecimal.valueOf(-180)) < 0 || longitude.compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new IllegalArgumentException("longitude must be between -180 and 180");
        }
        return longitude;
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
