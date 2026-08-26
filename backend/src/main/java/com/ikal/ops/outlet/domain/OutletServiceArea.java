package com.ikal.ops.outlet.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "outlet_service_areas")
public class OutletServiceArea extends BaseEntity {

    @Column(name = "outlet_id", nullable = false, updatable = false)
    private UUID outletId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "city", length = 120)
    private String city;

    @Column(name = "city_id")
    private UUID cityId;

    @Column(name = "neighborhood_id")
    private UUID neighborhoodId;

    @Enumerated(EnumType.STRING)
    @Column(name = "area_type", nullable = false, length = 50)
    private ServiceAreaType areaType;

    @Column(name = "radius_km", precision = 8, scale = 3)
    private BigDecimal radiusKm;

    @Column(name = "center_latitude", precision = 9, scale = 6)
    private BigDecimal centerLatitude;

    @Column(name = "center_longitude", precision = 9, scale = 6)
    private BigDecimal centerLongitude;

    @Column(name = "geo_json")
    private String geoJson;

    @Column(name = "pickup_enabled", nullable = false)
    private boolean pickupEnabled;

    @Column(name = "delivery_enabled", nullable = false)
    private boolean deliveryEnabled;

    @Column(name = "sales_channel_id")
    private UUID salesChannelId;

    @Column(name = "delivery_fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal deliveryFee = BigDecimal.ZERO;

    @Column(name = "minimum_order_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal minimumOrderAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ServiceAreaStatus status;

    protected OutletServiceArea() {}

    public OutletServiceArea(UUID outletId, String nameEn, String nameAr) {
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        this.status = ServiceAreaStatus.ACTIVE;
        this.areaType = ServiceAreaType.CITY;
        this.pickupEnabled = true;
        this.deliveryEnabled = true;
        rename(nameEn, nameAr);
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void updateCoverage(
            ServiceAreaType areaType,
            String city,
            BigDecimal radiusKm,
            BigDecimal centerLatitude,
            BigDecimal centerLongitude,
            String geoJson,
            boolean pickupEnabled,
            boolean deliveryEnabled,
            UUID salesChannelId) {
        updateCoverage(areaType, city, null, null, radiusKm, centerLatitude, centerLongitude,
                geoJson, pickupEnabled, deliveryEnabled, salesChannelId);
    }

    public void updateCoverage(
            ServiceAreaType areaType,
            String city,
            UUID cityId,
            UUID neighborhoodId,
            BigDecimal radiusKm,
            BigDecimal centerLatitude,
            BigDecimal centerLongitude,
            String geoJson,
            boolean pickupEnabled,
            boolean deliveryEnabled,
            UUID salesChannelId) {
        updateCoverage(areaType, city, cityId, neighborhoodId, radiusKm,
                centerLatitude, centerLongitude, geoJson, pickupEnabled,
                deliveryEnabled, salesChannelId, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public void updateCoverage(
            ServiceAreaType areaType, String city, UUID cityId, UUID neighborhoodId,
            BigDecimal radiusKm, BigDecimal centerLatitude, BigDecimal centerLongitude,
            String geoJson, boolean pickupEnabled, boolean deliveryEnabled,
            UUID salesChannelId, BigDecimal deliveryFee, BigDecimal minimumOrderAmount) {
        this.areaType = areaType == null ? ServiceAreaType.CITY : areaType;
        this.city = StringUtils.hasText(city) ? city.trim() : null;
        this.cityId = cityId;
        this.neighborhoodId = neighborhoodId;
        this.radiusKm = radiusKm;
        this.centerLatitude = centerLatitude;
        this.centerLongitude = centerLongitude;
        this.geoJson = StringUtils.hasText(geoJson) ? geoJson.trim() : null;
        this.pickupEnabled = pickupEnabled;
        this.deliveryEnabled = deliveryEnabled;
        this.salesChannelId = salesChannelId;
        this.deliveryFee = nonNegative(deliveryFee, "deliveryFee");
        this.minimumOrderAmount = nonNegative(minimumOrderAmount, "minimumOrderAmount");
    }

    public void changeStatus(ServiceAreaStatus status) {
        this.status = Objects.requireNonNull(status, "status is required");
    }

    public UUID getOutletId() {
        return outletId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getCity() {
        return city;
    }

    public UUID getCityId() {
        return cityId;
    }

    public UUID getNeighborhoodId() {
        return neighborhoodId;
    }

    public ServiceAreaType getAreaType() {
        return areaType;
    }

    public BigDecimal getRadiusKm() {
        return radiusKm;
    }

    public BigDecimal getCenterLatitude() {
        return centerLatitude;
    }

    public BigDecimal getCenterLongitude() {
        return centerLongitude;
    }

    public String getGeoJson() {
        return geoJson;
    }

    public boolean isPickupEnabled() {
        return pickupEnabled;
    }

    public boolean isDeliveryEnabled() {
        return deliveryEnabled;
    }

    public UUID getSalesChannelId() {
        return salesChannelId;
    }

    public BigDecimal getDeliveryFee() { return deliveryFee; }

    public BigDecimal getMinimumOrderAmount() { return minimumOrderAmount; }

    public ServiceAreaStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static BigDecimal nonNegative(BigDecimal value, String field) {
        BigDecimal normalized = value == null ? BigDecimal.ZERO : value;
        if (normalized.signum() < 0) throw new IllegalArgumentException(field + " must be non-negative");
        return normalized;
    }
}
