package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import java.nio.file.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture") class PurchasingArchitectureTest {
    @Test void migrationCreatesDedicatedAggregatesAndExactTotals() throws Exception {String sql=Files.readString(Path.of("src","main","resources","db","migration","V193__activate_purchasing_domain.sql"));assertThat(sql).contains("CREATE TABLE purchasing_suppliers","CREATE TABLE purchase_orders","CREATE TABLE purchase_order_lines","CREATE TABLE goods_receipts","CREATE TABLE goods_receipt_lines","grand_total = subtotal + tax_total","total = subtotal + tax_amount");}
    @Test void receiptsAppendInventoryMovementsAndGenericDocumentsAreRetired() throws Exception {Path root=Path.of("src","main","java","com","ikal","ops");String service=Files.readString(root.resolve("purchasing/service/PurchasingService.java"));String legacy=Files.readString(root.resolve("mgmt/api/IfmCompletenessController.java"));String generic=Files.readString(root.resolve("mgmt/service/ManagementDocumentService.java"));assertThat(service).contains("StockMovementType.RECEIPT","\"GOODS_RECEIPT\"","line.receive(requestLine.quantity())");assertThat(legacy).doesNotContain("/purchasing/suppliers","/purchasing/orders","/purchasing/receipts");assertThat(generic).doesNotContain("PURCHASE_SUPPLIER","PURCHASE_ORDER","GOODS_RECEIPT");}
}
