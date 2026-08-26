package com.ikal.ops.inventory.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "inventory_items")
public class InventoryItem extends IkalScopedEntity {
  @Column(name = "product_variant_id", nullable = false, updatable = false)
  private UUID productVariantId;

  @Column(name = "code", nullable = false, length = 100)
  private String code;

  @Column(name = "name_en", nullable = false)
  private String nameEn;

  @Column(name = "name_ar", nullable = false)
  private String nameAr;

  @Column(name = "base_unit", nullable = false, length = 30)
  private String baseUnit;

  @Column(name = "reorder_level", nullable = false, precision = 19, scale = 4)
  private BigDecimal reorderLevel;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private InventoryStatus status;

  protected InventoryItem() {}

  public InventoryItem(
      UUID companyId,
      UUID productVariantId,
      String code,
      String nameEn,
      String nameAr,
      String baseUnit,
      BigDecimal reorderLevel) {
    super(companyId);
    this.productVariantId =
        Objects.requireNonNull(productVariantId, "productVariantId is required");
    update(code, nameEn, nameAr, baseUnit, reorderLevel, InventoryStatus.ACTIVE);
  }

  public void update(
      String code,
      String nameEn,
      String nameAr,
      String baseUnit,
      BigDecimal reorderLevel,
      InventoryStatus status) {
    this.code = code(code);
    this.nameEn = text(nameEn, "nameEn");
    this.nameAr = text(nameAr, "nameAr");
    this.baseUnit = code(baseUnit);
    this.reorderLevel = quantity(reorderLevel, true, "reorderLevel");
    this.status = Objects.requireNonNull(status, "status is required");
  }

  public static BigDecimal quantity(BigDecimal value, boolean allowZero, String field) {
    if (value == null
        || value.scale() > 4
        || (allowZero ? value.signum() < 0 : value.signum() <= 0)) {
      throw new IllegalArgumentException(field + " is invalid");
    }
    return value.setScale(4, RoundingMode.UNNECESSARY);
  }

  public static String text(String value, String field) {
    if (value == null || value.isBlank())
      throw new IllegalArgumentException(field + " is required");
    return value.trim();
  }

  public static String code(String value) {
    String normalized = text(value, "code").toUpperCase(Locale.ROOT);
    if (!normalized.matches("[A-Z0-9][A-Z0-9._-]{0,99}"))
      throw new IllegalArgumentException("code is invalid");
    return normalized;
  }

  public UUID getProductVariantId() {
    return productVariantId;
  }

  public String getCode() {
    return code;
  }

  public String getNameEn() {
    return nameEn;
  }

  public String getNameAr() {
    return nameAr;
  }

  public String getBaseUnit() {
    return baseUnit;
  }

  public BigDecimal getReorderLevel() {
    return reorderLevel;
  }

  public InventoryStatus getStatus() {
    return status;
  }
}
