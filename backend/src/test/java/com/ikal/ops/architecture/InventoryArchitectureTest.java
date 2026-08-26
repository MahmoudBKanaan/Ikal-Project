package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class InventoryArchitectureTest {
  @Test
  void balancesAreDerivedFromAnAppendOnlyMovementLedger() throws Exception {
    String migration =
        Files.readString(
            Path.of(
                "src",
                "main",
                "resources",
                "db",
                "migration",
                "V192__activate_inventory_ledger.sql"));
    assertThat(migration)
        .contains(
            "CREATE VIEW inventory_balances",
            "SUM(quantity_delta)",
            "reject_stock_movement_mutation",
            "BEFORE UPDATE OR DELETE ON stock_movements",
            "BEFORE TRUNCATE ON stock_movements",
            "GROUP BY ikal_company_id, storage_location_id, inventory_item_id, inventory_lot_id")
        .doesNotContain("CREATE TABLE inventory_balances");
  }

  @Test
  void inventoryRoutesNoLongerUseManagementDocuments() throws Exception {
    Path root = Path.of("src", "main", "java", "com", "ikal", "ops");
    String controller = Files.readString(root.resolve("inventory/api/InventoryController.java"));
    String completeness = Files.readString(root.resolve("mgmt/api/IfmCompletenessController.java"));
    String service = Files.readString(root.resolve("inventory/service/InventoryService.java"));
    assertThat(controller)
        .contains("/api/v1/inventory", "createStockAdjustment", "completeStockCount");
    assertThat(completeness)
        .doesNotContain(
            "/inventory/items",
            "/inventory/locations",
            "/inventory/balances",
            "/inventory/movements",
            "/inventory/counts");
    assertThat(service)
        .contains("StockMovementRepository", "COUNT_RECONCILIATION")
        .doesNotContain("ManagementDocument");
  }

  @Test
  void readsAndWritesUseSeparatePermissionsAndLocationScopeConcealment() throws Exception {
    Path root = Path.of("src", "main", "java", "com", "ikal", "ops", "inventory");
    String controller = Files.readString(root.resolve("api/InventoryController.java"));
    String service = Files.readString(root.resolve("service/InventoryService.java"));
    assertThat(controller)
        .contains(
            "hasAuthority('inventory.read')",
            "hasAuthority('inventory.manage')",
            "searchInventoryLots",
            "createInventoryLot",
            "updateInventoryLot");
    assertThat(service)
        .contains(
            "canAccess(location, user, READ)",
            "RequiredScope.outlet",
            "RequiredScope.kitchen",
            "user.ikalCompanyId()")
        .doesNotContain("saveBalance", "updateBalance");
  }
}
