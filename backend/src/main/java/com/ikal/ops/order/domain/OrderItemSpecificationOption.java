package com.ikal.ops.order.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.money.MoneyValues;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Immutable specification and option identity/name/price snapshot for an ordered item. */
@Entity
@Table(name = "order_item_specification_options")
public class OrderItemSpecificationOption extends BaseEntity {
    @Column(name = "order_item_id", nullable = false, updatable = false) private UUID orderItemId;
    @Column(name = "specification_id", nullable = false, updatable = false) private UUID specificationId;
    @Column(name = "option_id", nullable = false, updatable = false) private UUID optionId;
    @Column(name = "specification_name_snapshot_en", nullable = false, updatable = false) private String specificationNameSnapshotEn;
    @Column(name = "specification_name_snapshot_ar", nullable = false, updatable = false) private String specificationNameSnapshotAr;
    @Column(name = "option_name_snapshot_en", nullable = false, updatable = false) private String optionNameSnapshotEn;
    @Column(name = "option_name_snapshot_ar", nullable = false, updatable = false) private String optionNameSnapshotAr;
    @Column(name = "price_delta_snapshot", nullable = false, updatable = false, precision = 19, scale = 4) private BigDecimal priceDeltaSnapshot;

    protected OrderItemSpecificationOption() { }

    public OrderItemSpecificationOption(UUID orderItemId, UUID specificationId, UUID optionId,
            String specificationNameSnapshotEn, String specificationNameSnapshotAr,
            String optionNameSnapshotEn, String optionNameSnapshotAr, BigDecimal priceDeltaSnapshot) {
        this.orderItemId = Objects.requireNonNull(orderItemId);
        this.specificationId = Objects.requireNonNull(specificationId);
        this.optionId = Objects.requireNonNull(optionId);
        this.specificationNameSnapshotEn = requireText(specificationNameSnapshotEn);
        this.specificationNameSnapshotAr = requireText(specificationNameSnapshotAr);
        this.optionNameSnapshotEn = requireText(optionNameSnapshotEn);
        this.optionNameSnapshotAr = requireText(optionNameSnapshotAr);
        this.priceDeltaSnapshot = MoneyValues.requireSigned(priceDeltaSnapshot);
    }

    public UUID getOrderItemId() { return orderItemId; }
    public UUID getSpecificationId() { return specificationId; }
    public UUID getOptionId() { return optionId; }
    public String getSpecificationNameSnapshotEn() { return specificationNameSnapshotEn; }
    public String getSpecificationNameSnapshotAr() { return specificationNameSnapshotAr; }
    public String getOptionNameSnapshotEn() { return optionNameSnapshotEn; }
    public String getOptionNameSnapshotAr() { return optionNameSnapshotAr; }
    public BigDecimal getPriceDeltaSnapshot() { return priceDeltaSnapshot; }

    private static String requireText(String value) {
        if (value == null || value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("snapshot text is invalid");
        }
        return value.trim();
    }
}

