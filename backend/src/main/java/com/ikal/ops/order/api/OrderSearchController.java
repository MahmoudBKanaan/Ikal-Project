package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.ManagementOrderSummary;
import com.ikal.ops.order.dto.OrderSearchQuery;
import com.ikal.ops.order.service.ManagementOrderSearchService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderSearchController {
    private final ManagementOrderSearchService searchService;

    public OrderSearchController(ManagementOrderSearchService searchService) {
        this.searchService = Objects.requireNonNull(searchService, "searchService is required");
    }

    @GetMapping
    @Operation(operationId = "searchOrders")
    @PreAuthorize("hasAuthority('orders.order.read')")
    public ApiResponse<PageResponse<ManagementOrderSummary>> search(
            CurrentUser currentUser,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) UUID kitchenId,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) UUID salesChannelId,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "false") boolean operational,
            @RequestParam(required = false) OrderType orderType,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant placedFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant placedTo,
            @RequestParam(required = false, name = "query") String customerQuery,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(searchService.search(new OrderSearchQuery(
                legalEntityId, brandId, outletId, kitchenId, customerId, salesChannelId,
                status, operational, orderType, placedFrom, placedTo, customerQuery,
                PaginationRequest.of(page, size)),
                currentUser));
    }
}
