package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Customer-owned delivery address defined by SKB v3 section 22.2. */
@Entity
@Table(name = "customer_addresses")
public class CustomerAddress extends BaseEntity {

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "label", nullable = false, length = 100)
    private String label;

    @Column(name = "city_id")
    private UUID cityId;

    @Column(name = "neighborhood_id")
    private UUID neighborhoodId;

    @Enumerated(EnumType.STRING)
    @Column(name = "location_resolution_status", nullable = false, length = 20)
    private LocationResolutionStatus locationResolutionStatus = LocationResolutionStatus.UNRESOLVED;

    @Column(name = "city", nullable = false, length = 120)
    private String city;

    @Column(name = "district", nullable = false, length = 120)
    private String district;

    @Column(name = "address_line", nullable = false, length = 500)
    private String addressLine;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "default_address", nullable = false)
    private boolean defaultAddress;

    protected CustomerAddress() {
    }

    public CustomerAddress(
            UUID customerId,
            String label,
            String city,
            String district,
            String addressLine,
            BigDecimal latitude,
            BigDecimal longitude,
            boolean defaultAddress) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        applyAddress(label, city, district, addressLine, latitude, longitude);
        this.locationResolutionStatus = LocationResolutionStatus.UNRESOLVED;
        this.cityId = null;
        this.neighborhoodId = null;
        this.defaultAddress = defaultAddress;
    }

    public CustomerAddress(
            UUID customerId,
            String label,
            SaudiCity city,
            SaudiNeighborhood neighborhood,
            String addressLine,
            BigDecimal latitude,
            BigDecimal longitude,
            boolean defaultAddress) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        applyCanonicalLocation(city, neighborhood);
        applyAddress(label, this.city, this.district, addressLine, latitude, longitude);
        this.defaultAddress = defaultAddress;
    }

    public void assignCanonicalLocation(SaudiCity city, SaudiNeighborhood neighborhood) {
        applyCanonicalLocation(city, neighborhood);
    }

    public void update(
            String label,
            String city,
            String district,
            String addressLine,
            BigDecimal latitude,
            BigDecimal longitude) {
        String updatedLabel = requirePlainText(label, "label", 100);
        String updatedCity = requirePlainText(city, "city", 120);
        String updatedDistrict = requirePlainText(district, "district", 120);
        String updatedAddressLine = requirePlainText(addressLine, "addressLine", 500);
        BigDecimal updatedLatitude = validateLatitude(latitude);
        BigDecimal updatedLongitude = validateLongitude(longitude);
        this.label = updatedLabel;
        this.city = updatedCity;
        this.district = updatedDistrict;
        this.addressLine = updatedAddressLine;
        this.latitude = updatedLatitude;
        this.longitude = updatedLongitude;
    }

    public void update(
            String label,
            SaudiCity city,
            SaudiNeighborhood neighborhood,
            String addressLine,
            BigDecimal latitude,
            BigDecimal longitude) {
        applyCanonicalLocation(city, neighborhood);
        update(label, this.city, this.district, addressLine, latitude, longitude);
    }

    public boolean isResolvedForDelivery() {
        return locationResolutionStatus == LocationResolutionStatus.RESOLVED
                && cityId != null
                && neighborhoodId != null;
    }

    public void makeDefault() {
        defaultAddress = true;
    }

    public void clearDefault() {
        defaultAddress = false;
    }

    public boolean belongsToCustomer(UUID customerId) {
        return this.customerId.equals(customerId);
    }

    public UUID getCustomerId() { return customerId; }
    public String getLabel() { return label; }
    public UUID getCityId() { return cityId; }
    public UUID getNeighborhoodId() { return neighborhoodId; }
    public LocationResolutionStatus getLocationResolutionStatus() {
        return locationResolutionStatus;
    }
    public String getCity() { return city; }
    public String getDistrict() { return district; }
    public String getAddressLine() { return addressLine; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public boolean isDefaultAddress() { return defaultAddress; }

    private void applyCanonicalLocation(SaudiCity city, SaudiNeighborhood neighborhood) {
        SaudiCity requiredCity = SaudiCity.requireActive(city);
        SaudiNeighborhood requiredNeighborhood = Objects.requireNonNull(
                neighborhood, "neighborhood is required");
        if (!requiredNeighborhood.isActive()) {
            throw new IllegalArgumentException("neighborhood is inactive");
        }
        if (!requiredNeighborhood.belongsToCity(requiredCity.getId())) {
            throw new IllegalArgumentException("neighborhood does not belong to city");
        }
        this.cityId = requiredCity.getId();
        this.neighborhoodId = requiredNeighborhood.getId();
        this.city = requiredCity.getNameEn();
        this.district = requiredNeighborhood.getNameEn();
        this.locationResolutionStatus = LocationResolutionStatus.RESOLVED;
    }

    private void applyAddress(
            String label, String city, String district, String addressLine,
            BigDecimal latitude, BigDecimal longitude) {
        this.label = requirePlainText(label, "label", 100);
        this.city = requirePlainText(city, "city", 120);
        this.district = requirePlainText(district, "district", 120);
        this.addressLine = requirePlainText(addressLine, "addressLine", 500);
        this.latitude = validateLatitude(latitude);
        this.longitude = validateLongitude(longitude);
    }

    private static BigDecimal validateLatitude(BigDecimal value) {
        if (value != null && (value.compareTo(BigDecimal.valueOf(-90)) < 0
                || value.compareTo(BigDecimal.valueOf(90)) > 0)) {
            throw new IllegalArgumentException("latitude must be between -90 and 90");
        }
        return value;
    }

    private static BigDecimal validateLongitude(BigDecimal value) {
        if (value != null && (value.compareTo(BigDecimal.valueOf(-180)) < 0
                || value.compareTo(BigDecimal.valueOf(180)) > 0)) {
            throw new IllegalArgumentException("longitude must be between -180 and 180");
        }
        return value;
    }

    private static String requirePlainText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.length() > maximumLength
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
