package com.ikal.ops.kitchen.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.kitchen.dto.OutletKitchenPrinterRequest;
import com.ikal.ops.kitchen.dto.OutletKitchenPrinterResponse;
import com.ikal.ops.kitchen.service.OutletKitchenPrinterService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings/outlet-printers")
public class OutletKitchenPrinterController {
    private final OutletKitchenPrinterService service;

    public OutletKitchenPrinterController(OutletKitchenPrinterService service) {
        this.service = Objects.requireNonNull(service);
    }

    @GetMapping("/{outletId}")
    @PreAuthorize("hasAnyAuthority('config.read','config.manage','kitchen.manage')")
    @Operation(operationId = "getOutletKitchenPrinter")
    public ApiResponse<OutletKitchenPrinterResponse> get(
            @PathVariable UUID outletId, CurrentUser user) {
        return ApiResponse.success(service.get(outletId, user));
    }

    @PutMapping("/{outletId}")
    @PreAuthorize("hasAnyAuthority('config.manage','kitchen.manage')")
    @Operation(operationId = "saveOutletKitchenPrinter")
    public ApiResponse<OutletKitchenPrinterResponse> save(@PathVariable UUID outletId,
            @Valid @RequestBody OutletKitchenPrinterRequest request, CurrentUser user) {
        return ApiResponse.success(service.save(outletId, request, user));
    }
}
