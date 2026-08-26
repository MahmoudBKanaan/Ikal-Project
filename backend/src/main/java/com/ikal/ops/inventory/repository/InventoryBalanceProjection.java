package com.ikal.ops.inventory.repository;

import java.math.BigDecimal;
import java.util.UUID;

public interface InventoryBalanceProjection {
    UUID getLocationId();
    UUID getItemId();
    UUID getLotId();
    BigDecimal getQuantity();
}
