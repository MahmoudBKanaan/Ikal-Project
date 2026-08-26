package com.ikal.ops.kitchen.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "kitchen_stations")
public class KitchenStation extends BaseEntity {

    @Column(name = "kitchen_id", nullable = false, updatable = false)
    private UUID kitchenId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private KitchenStationStatus status;

    protected KitchenStation() {}

    public KitchenStation(UUID kitchenId, String nameEn, String nameAr, int sortOrder) {
        this.kitchenId = Objects.requireNonNull(kitchenId, "kitchenId is required");
        rename(nameEn, nameAr);
        changeSortOrder(sortOrder);
        this.status = KitchenStationStatus.ACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changeSortOrder(int sortOrder) {
        if (sortOrder < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        this.sortOrder = sortOrder;
    }

    public void activate() {
        this.status = KitchenStationStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = KitchenStationStatus.INACTIVE;
    }

    public UUID getKitchenId() {
        return kitchenId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public KitchenStationStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
