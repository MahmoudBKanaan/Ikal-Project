package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Authoritative outlet-level availability for one menu item (SKB v3 section 19.13). */
@Entity
@Table(
        name = "branch_availabilities",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_branch_availabilities_item_outlet",
                columnNames = {"menu_item_id", "outlet_id"}))
public class BranchAvailability extends BaseEntity {

    @Column(name = "menu_item_id", nullable = false, updatable = false)
    private UUID menuItemId;

    @Column(name = "outlet_id", nullable = false, updatable = false)
    private UUID outletId;

    @Column(name = "kitchen_id")
    private UUID kitchenId;

    @Column(name = "available", nullable = false)
    private boolean available;

    @Column(name = "unavailable_reason_en", length = 500)
    private String unavailableReasonEn;

    @Column(name = "unavailable_reason_ar", length = 500)
    private String unavailableReasonAr;

    protected BranchAvailability() {
    }

    public BranchAvailability(
            UUID menuItemId,
            UUID outletId,
            UUID kitchenId,
            boolean available,
            String unavailableReasonEn,
            String unavailableReasonAr) {
        this.menuItemId = Objects.requireNonNull(menuItemId, "menuItemId is required");
        this.outletId = Objects.requireNonNull(outletId, "outletId is required");
        changeAvailability(available, kitchenId, unavailableReasonEn, unavailableReasonAr);
    }

    public void markAvailable(UUID kitchenId) {
        changeAvailability(true, kitchenId, null, null);
    }

    public void markUnavailable(String reasonEn, String reasonAr) {
        changeAvailability(false, null, reasonEn, reasonAr);
    }

    public void changeAvailability(
            boolean available, UUID kitchenId, String reasonEn, String reasonAr) {
        this.available = available;
        if (available) {
            this.kitchenId = Objects.requireNonNull(
                    kitchenId, "kitchenId is required when available");
            unavailableReasonEn = null;
            unavailableReasonAr = null;
            return;
        }
        this.kitchenId = null;
        unavailableReasonEn = requireText(reasonEn, "unavailableReasonEn is required");
        unavailableReasonAr = requireText(reasonAr, "unavailableReasonAr is required");
    }

    public boolean appliesTo(UUID menuItemId, UUID outletId) {
        return this.menuItemId.equals(menuItemId) && this.outletId.equals(outletId);
    }

    public UUID getMenuItemId() {
        return menuItemId;
    }

    public UUID getOutletId() {
        return outletId;
    }

    public UUID getKitchenId() {
        return kitchenId;
    }

    public boolean isAvailable() {
        return available;
    }

    public String getUnavailableReasonEn() {
        return unavailableReasonEn;
    }

    public String getUnavailableReasonAr() {
        return unavailableReasonAr;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
