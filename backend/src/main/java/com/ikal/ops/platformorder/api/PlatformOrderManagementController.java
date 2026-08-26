package com.ikal.ops.platformorder.api;

import static com.ikal.ops.platformorder.dto.PlatformOrderDtos.*;
import com.ikal.ops.common.api.*;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import com.ikal.ops.platformorder.service.PlatformOrderManagementService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/platform-orders")
@PreAuthorize("hasAnyAuthority('integration.manage','platform_order.manage')")
public class PlatformOrderManagementController {
    private final PlatformOrderManagementService orders;
    public PlatformOrderManagementController(PlatformOrderManagementService orders) { this.orders=orders; }

    @GetMapping
    @Operation(operationId = "searchPlatformOrders")
    public ApiResponse<PageResponse<SummaryResponse>> searchPlatformOrders(
            @RequestParam(required=false) Integer page,@RequestParam(required=false) Integer size,
            @RequestParam(required=false) String provider,
            @RequestParam(required=false) String externalOrderId,
            @RequestParam(required=false) PlatformPayloadStatus status,CurrentUser user) {
        return ApiResponse.success(orders.search(PaginationRequest.of(page,size),provider,
                externalOrderId,status,user));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getPlatformOrderPayload")
    public ApiResponse<DetailResponse> getPlatformOrderPayload(@PathVariable UUID id,CurrentUser user) {
        return ApiResponse.success(orders.detail(id,user));
    }

    @PostMapping("/{id}/map")
    @Operation(operationId = "mapPlatformOrderPayload")
    public ApiResponse<DetailResponse> mapPlatformOrderPayload(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,CurrentUser user) {
        return ApiResponse.success(orders.map(id,key,user));
    }

    @PostMapping("/{id}/reprocess")
    @Operation(operationId = "reprocessPlatformOrderPayload")
    public ApiResponse<DetailResponse> reprocessPlatformOrderPayload(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,CurrentUser user) {
        return ApiResponse.success(orders.reprocess(id,key,user));
    }
}
