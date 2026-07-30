package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
        this.defaultAddress = defaultAddress;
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
    public String getCity() { return city; }
    public String getDistrict() { return district; }
    public String getAddressLine() { return addressLine; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public boolean isDefaultAddress() { return defaultAddress; }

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
