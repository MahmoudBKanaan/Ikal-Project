package com.ikal.ops.delivery.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "delivery_zones")
public class DeliveryZone extends IkalScopedEntity {
    @Column(name = "outlet_id", nullable = false, updatable = false) private UUID outletId;
    @Column(name = "code", nullable = false, length = 80) private String code;
    @Column(name = "name_en", nullable = false, length = 255) private String nameEn;
    @Column(name = "name_ar", nullable = false, length = 255) private String nameAr;
    @Enumerated(EnumType.STRING)
    @Column(name = "geometry_type", nullable = false, length = 20) private DeliveryGeometryType geometryType;
    @Column(name = "center_latitude", precision = 9, scale = 6) private BigDecimal centerLatitude;
    @Column(name = "center_longitude", precision = 9, scale = 6) private BigDecimal centerLongitude;
    @Column(name = "radius_km", precision = 8, scale = 3) private BigDecimal radiusKm;
    @Column(name = "geo_json") private String geoJson;
    @Column(name = "delivery_fee", nullable = false, precision = 19, scale = 4) private BigDecimal deliveryFee;
    @Column(name = "minimum_order", nullable = false, precision = 19, scale = 4) private BigDecimal minimumOrder;
    @Column(name = "estimated_minutes", nullable = false) private int estimatedMinutes;
    @Column(name = "currency", nullable = false, length = 3) private String currency;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20) private DeliveryZoneStatus status;

    protected DeliveryZone() {}

    public DeliveryZone(UUID companyId, UUID outletId, String code, String nameEn, String nameAr) {
        super(companyId);
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        this.code = requireText(code, "code is required").toUpperCase(Locale.ROOT);
        rename(nameEn, nameAr);
        this.status = DeliveryZoneStatus.ACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void configure(DeliveryGeometryType type, BigDecimal latitude, BigDecimal longitude,
            BigDecimal radiusKm, String geoJson, BigDecimal fee, BigDecimal minimumOrder,
            int estimatedMinutes, String currency, DeliveryZoneStatus status) {
        this.geometryType = Objects.requireNonNull(type, "geometryType is required");
        if (type == DeliveryGeometryType.RADIUS) {
            this.centerLatitude = coordinate(latitude, -90, 90, "centerLatitude");
            this.centerLongitude = coordinate(longitude, -180, 180, "centerLongitude");
            this.radiusKm = positive(radiusKm, "radiusKm");
            this.geoJson = null;
        } else {
            this.centerLatitude = latitude == null ? null : coordinate(latitude, -90, 90, "centerLatitude");
            this.centerLongitude = longitude == null ? null : coordinate(longitude, -180, 180, "centerLongitude");
            this.radiusKm = null;
            this.geoJson = requireText(geoJson, "geoJson is required for polygon zones");
            if (!DeliveryZoneCoverage.isValidPolygonGeoJson(this.geoJson)) {
                throw new IllegalArgumentException(
                        "geoJson must contain a valid GeoJSON Polygon with closed rings");
            }
        }
        this.deliveryFee = nonNegative(fee, "deliveryFee");
        this.minimumOrder = nonNegative(minimumOrder, "minimumOrder");
        if (estimatedMinutes < 1 || estimatedMinutes > 1440) {
            throw new IllegalArgumentException("estimatedMinutes must be between 1 and 1440");
        }
        this.estimatedMinutes = estimatedMinutes;
        this.currency = Currency.getInstance(requireText(currency, "currency is required").toUpperCase(Locale.ROOT)).getCurrencyCode();
        this.status = Objects.requireNonNull(status, "status is required");
    }

    private static BigDecimal coordinate(BigDecimal value, int min, int max, String field) {
        Objects.requireNonNull(value, field + " is required");
        if (value.compareTo(BigDecimal.valueOf(min)) < 0 || value.compareTo(BigDecimal.valueOf(max)) > 0) {
            throw new IllegalArgumentException(field + " is outside its valid range");
        }
        return value;
    }
    private static BigDecimal positive(BigDecimal value, String field) {
        if (Objects.requireNonNull(value, field + " is required").signum() <= 0) throw new IllegalArgumentException(field + " must be positive");
        return value;
    }
    private static BigDecimal nonNegative(BigDecimal value, String field) {
        if (Objects.requireNonNull(value, field + " is required").signum() < 0) throw new IllegalArgumentException(field + " must not be negative");
        return value;
    }
    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(message);
        return value.trim();
    }

    public UUID getOutletId() { return outletId; }
    public String getCode() { return code; }
    public String getNameEn() { return nameEn; }
    public String getNameAr() { return nameAr; }
    public DeliveryGeometryType getGeometryType() { return geometryType; }
    public BigDecimal getCenterLatitude() { return centerLatitude; }
    public BigDecimal getCenterLongitude() { return centerLongitude; }
    public BigDecimal getRadiusKm() { return radiusKm; }
    public String getGeoJson() { return geoJson; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getMinimumOrder() { return minimumOrder; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public String getCurrency() { return currency; }
    public DeliveryZoneStatus getStatus() { return status; }
}
