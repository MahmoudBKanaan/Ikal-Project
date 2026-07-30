package com.ikal.ops.menu.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.money.MoneyValues;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Bilingual selectable option and signed price adjustment in a modifier group. */
@Entity
@Table(name = "modifiers")
public class Modifier extends BaseEntity {

    @Column(name = "modifier_group_id", nullable = false, updatable = false)
    private UUID modifierGroupId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "price_delta", nullable = false, precision = 19, scale = 4)
    private BigDecimal priceDelta;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ModifierStatus status;

    protected Modifier() {
    }

    public Modifier(UUID modifierGroupId, String nameEn, String nameAr, BigDecimal priceDelta) {
        this.modifierGroupId = Objects.requireNonNull(
                modifierGroupId, "modifierGroupId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.priceDelta = MoneyValues.requireSigned(priceDelta);
        status = ModifierStatus.ACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void changePriceDelta(BigDecimal priceDelta) {
        this.priceDelta = MoneyValues.requireSigned(priceDelta);
    }

    public void activate() {
        changeStatus(ModifierStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(ModifierStatus.INACTIVE, reason);
    }

    public void changeStatus(ModifierStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == ModifierStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Modifier cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getModifierGroupId() {
        return modifierGroupId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public BigDecimal getPriceDelta() {
        return priceDelta;
    }

    public ModifierStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
