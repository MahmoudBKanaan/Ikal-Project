package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.money.Currencies;
import com.ikal.ops.common.money.MoneyValues;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Outlet- and channel-aware dated price for one menu item (SKB v3 section 19.7). */
@Entity
@Table(name = "menu_item_prices")
public class MenuItemPrice extends BaseEntity {

    @Column(name = "menu_item_id", nullable = false, updatable = false)
    private UUID menuItemId;

    @Column(name = "outlet_id", updatable = false)
    private UUID outletId;

    @Column(name = "sales_channel_id", updatable = false)
    private UUID salesChannelId;

    @Column(name = "price", nullable = false, precision = 19, scale = 4)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "tax_included", nullable = false)
    private boolean taxIncluded;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private PriceStatus status;

    protected MenuItemPrice() {
    }

    public MenuItemPrice(
            UUID menuItemId,
            UUID outletId,
            UUID salesChannelId,
            BigDecimal price,
            String currency,
            boolean taxIncluded,
            LocalDate validFrom,
            LocalDate validTo) {
        this.menuItemId = Objects.requireNonNull(menuItemId, "menuItemId is required");
        this.outletId = outletId;
        this.salesChannelId = salesChannelId;
        this.price = MoneyValues.requireNonNegative(price);
        this.currency = Currencies.requireValidIso(currency);
        this.taxIncluded = taxIncluded;
        this.validFrom = Objects.requireNonNull(validFrom, "validFrom is required");
        this.validTo = validTo;
        validateDateRange(validFrom, validTo);
        status = PriceStatus.ACTIVE;
    }

    public void changePrice(BigDecimal price, String currency, boolean taxIncluded) {
        this.price = MoneyValues.requireNonNegative(price);
        this.currency = Currencies.requireValidIso(currency);
        this.taxIncluded = taxIncluded;
    }

    public void reschedule(LocalDate validFrom, LocalDate validTo) {
        LocalDate requiredFrom = Objects.requireNonNull(validFrom, "validFrom is required");
        validateDateRange(requiredFrom, validTo);
        this.validFrom = requiredFrom;
        this.validTo = validTo;
    }

    public boolean isEffectiveOn(LocalDate date) {
        Objects.requireNonNull(date, "date is required");
        return status == PriceStatus.ACTIVE
                && !date.isBefore(validFrom)
                && (validTo == null || !date.isAfter(validTo));
    }

    public void activate() {
        changeStatus(PriceStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(PriceStatus.INACTIVE, reason);
    }

    public void changeStatus(PriceStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == PriceStatus.INACTIVE && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Price cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getMenuItemId() {
        return menuItemId;
    }

    public UUID getOutletId() {
        return outletId;
    }

    public UUID getSalesChannelId() {
        return salesChannelId;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getCurrency() {
        return currency;
    }

    public boolean isTaxIncluded() {
        return taxIncluded;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public LocalDate getValidTo() {
        return validTo;
    }

    public PriceStatus getStatus() {
        return status;
    }

    private static void validateDateRange(LocalDate validFrom, LocalDate validTo) {
        if (validTo != null && validTo.isBefore(validFrom)) {
            throw new IllegalArgumentException("validTo must not be before validFrom");
        }
    }
}
