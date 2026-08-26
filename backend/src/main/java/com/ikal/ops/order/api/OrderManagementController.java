package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.order.dto.OrderAllowedActionsResponse;
import com.ikal.ops.order.dto.CashierMenuResponse;
import com.ikal.ops.order.dto.CashierOrderResponse;
import com.ikal.ops.order.dto.CreateCashierOrderRequest;
import com.ikal.ops.order.service.CashierMenuService;
import com.ikal.ops.order.service.CashierOrderService;
import com.ikal.ops.order.service.ManagementOrderDetailService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderManagementController {
    private final ManagementOrderDetailService detailService;
    private final CashierOrderService cashierOrders;
    private final CashierMenuService cashierMenus;

    @org.springframework.beans.factory.annotation.Autowired
    public OrderManagementController(
            ManagementOrderDetailService detailService,
            CashierOrderService cashierOrders,
            CashierMenuService cashierMenus) {
        this.detailService = Objects.requireNonNull(detailService, "detailService is required");
        this.cashierOrders = Objects.requireNonNull(cashierOrders, "cashierOrders is required");
        this.cashierMenus = Objects.requireNonNull(cashierMenus, "cashierMenus is required");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('orders.order.manage')")
    public ApiResponse<CashierOrderResponse> createCashierOrder(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateCashierOrderRequest request,
            CurrentUser currentUser) {
        return ApiResponse.success(cashierOrders.create(request, idempotencyKey, currentUser));
    }

    @GetMapping("/cashier-menu")
    @PreAuthorize("hasAuthority('orders.order.manage')")
    public ApiResponse<CashierMenuResponse> getCashierMenu(
            @RequestParam UUID brandId,
            @RequestParam UUID outletId,
            @RequestParam(defaultValue = "en") String locale,
            CurrentUser currentUser) {
        return ApiResponse.success(cashierMenus.getMenu(brandId, outletId, locale, currentUser));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('orders.order.read')")
    public ApiResponse<ManagementOrderDetail> getOrder(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(detailService.getOrder(id, currentUser));
    }

    @GetMapping("/{id}/allowed-actions")
    @PreAuthorize("hasAnyAuthority('orders.order.read','orders.order.manage')")
    public ApiResponse<OrderAllowedActionsResponse> getAllowedActions(
            @PathVariable UUID id, CurrentUser currentUser) {
        ManagementOrderDetail order = detailService.getOrder(id, currentUser);
        return ApiResponse.success(new OrderAllowedActionsResponse(
                order.version(), order.validActions()));
    }
}
