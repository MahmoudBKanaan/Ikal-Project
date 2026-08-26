package com.ikal.ops.inventory.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "storage_locations")
public class StorageLocation extends IkalScopedEntity {
    @Column(name = "outlet_id") private UUID outletId;
    @Column(name = "kitchen_id") private UUID kitchenId;
    @Column(name = "code", nullable = false, length = 100) private String code;
    @Column(name = "name_en", nullable = false) private String nameEn;
    @Column(name = "name_ar", nullable = false) private String nameAr;
    @Enumerated(EnumType.STRING)
    @Column(name = "location_type", nullable = false, length = 30) private StorageLocationType locationType;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20) private InventoryStatus status;

    protected StorageLocation() {}

    public StorageLocation(UUID companyId, UUID outletId, UUID kitchenId, String code,
            String nameEn, String nameAr, StorageLocationType type) {
        super(companyId);
        update(outletId, kitchenId, code, nameEn, nameAr, type, InventoryStatus.ACTIVE);
    }

    public void update(UUID outletId, UUID kitchenId, String code, String nameEn, String nameAr,
            StorageLocationType type, InventoryStatus status) {
        if ((outletId == null) == (kitchenId == null)) {
            throw new IllegalArgumentException("exactly one of outletId or kitchenId is required");
        }
        if (type == StorageLocationType.OUTLET_STORE && outletId == null) throw new IllegalArgumentException("outlet store requires outletId");
        if (type == StorageLocationType.KITCHEN_STORE && kitchenId == null) throw new IllegalArgumentException("kitchen store requires kitchenId");
        this.outletId = outletId;
        this.kitchenId = kitchenId;
        this.code = InventoryItem.code(code);
        this.nameEn = InventoryItem.text(nameEn, "nameEn");
        this.nameAr = InventoryItem.text(nameAr, "nameAr");
        this.locationType = Objects.requireNonNull(type, "locationType is required");
        this.status = Objects.requireNonNull(status, "status is required");
    }

    public UUID getOutletId() { return outletId; }
    public UUID getKitchenId() { return kitchenId; }
    public String getCode() { return code; }
    public String getNameEn() { return nameEn; }
    public String getNameAr() { return nameAr; }
    public StorageLocationType getLocationType() { return locationType; }
    public InventoryStatus getStatus() { return status; }
}
