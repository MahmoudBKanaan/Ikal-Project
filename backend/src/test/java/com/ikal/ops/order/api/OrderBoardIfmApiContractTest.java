package com.ikal.ops.order.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.order.dto.ManagementOrderItemDetail;
import com.ikal.ops.order.dto.ManagementOrderItemModifierDetail;
import com.ikal.ops.order.dto.ManagementOrderItemSpecificationDetail;
import com.ikal.ops.order.dto.ManagementOrderSummary;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class OrderBoardIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmOrdersBoardRouteSurface() throws Exception {
        assertController("OrderSearchController.java", "@GetMapping", "orders.order.read");
        assertController("OrderManagementController.java", "@GetMapping(\"/{id}\")", "orders.order.read");
        assertController("OrderAcceptanceController.java", "@PostMapping(\"/{id}/accept\")", "orders.order.accept");
        assertController("OrderKitchenDispatchController.java",
                "@PostMapping(\"/{id}/send-to-kitchen\")", "orders.order.manage");
        assertController("OrderReadyController.java", "@PostMapping(\"/{id}/ready\")", "orders.order.manage");
        assertController("OrderCompletionController.java", "@PostMapping(\"/{id}/complete\")", "orders.order.complete");
        assertController("OrderCancellationController.java", "@PostMapping(\"/{id}/cancel\")", "orders.order.cancel");
    }

    @Test
    void boardProjectionContainsOperationalTotalsAndBilingualSnapshots() {
        assertThat(componentNames(ManagementOrderSummary.class))
                .contains("id", "brandId", "outletId", "kitchenId", "orderType", "status",
                        "grandTotal", "currency", "placedAt");
        assertThat(componentNames(ManagementOrderDetail.class))
                .contains("subtotal", "discountTotal", "deliveryFee", "taxTotal", "grandTotal",
                        "items");
        assertThat(componentNames(ManagementOrderItemDetail.class))
                .contains("nameEn", "nameAr", "unitPrice", "modifiers", "specifications");
        assertThat(componentNames(ManagementOrderItemModifierDetail.class))
                .contains("nameEn", "nameAr", "priceDelta");
        assertThat(componentNames(ManagementOrderItemSpecificationDetail.class))
                .contains("specificationNameEn", "specificationNameAr",
                        "optionNameEn", "optionNameAr", "priceDelta");
    }

    @Test
    void boardQueriesUseOperationalScopesAndSafeListControls() throws Exception {
        String search = source("order/service/DefaultManagementOrderSearchService.java");
        String detail = source("order/service/DefaultManagementOrderDetailService.java");
        String listBoundary = source("common/api/ManagementListPaginationAdvice.java");

        assertThat(search).contains("RequiredScope.brand", "RequiredScope.outlet",
                "RequiredScope.kitchen", "RequiredScope.legalEntity", "permissionService.require");
        assertThat(detail).contains("RequiredScope.brand", "RequiredScope.outlet",
                "RequiredScope.kitchen", "permissionService.require");
        assertThat(listBoundary).contains("PaginationRequest.of", "SAFE_SORTS", "SAFE_FILTERS");
    }

    private static void assertController(String filename, String mapping, String permission)
            throws Exception {
        String source = source("order/api/" + filename);
        assertThat(source)
                .contains("@RequestMapping(\"/api/v1/orders\")", mapping)
                .contains("hasAuthority('" + permission + "')");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
