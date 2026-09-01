package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
import com.ikal.ops.customer.service.CustomerManagementAddressService;
import com.ikal.ops.order.dto.DeliveryServiceabilityAssessment;
import com.ikal.ops.order.service.DeliveryServiceabilityService;
import com.ikal.ops.outlet.service.OutletService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerManagementAddressController {
    private final CustomerManagementAddressService addressService;
    private final DeliveryServiceabilityService serviceability;
    private final OutletService outlets;

    public CustomerManagementAddressController(
            CustomerManagementAddressService addressService,
            DeliveryServiceabilityService serviceability,
            OutletService outlets) {
        this.addressService = Objects.requireNonNull(addressService, "addressService is required");
        this.serviceability = Objects.requireNonNull(serviceability, "serviceability is required");
        this.outlets = Objects.requireNonNull(outlets, "outlets is required");
    }

    @GetMapping("/{id}/addresses")
    @PreAuthorize("hasAuthority('customer.read')")
    public ApiResponse<List<ManagementCustomerAddressResponse>> list(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(addressService.list(id, currentUser));
    }

    @GetMapping("/{id}/addresses/{addressId}/serviceability")
    @PreAuthorize("hasAuthority('customer.read') and hasAuthority('outlet.read')")
    @Operation(operationId = "assessCustomerAddressServiceability")
    public ApiResponse<DeliveryServiceabilityAssessment> assessServiceability(
            @PathVariable UUID id, @PathVariable UUID addressId,
            @Parameter(required = true) @RequestParam(required = false) UUID outletId,
            CurrentUser currentUser) {
        boolean visible = addressService.list(id, currentUser).stream()
                .anyMatch(address -> address.id().equals(addressId));
        if (!visible) {
            throw NotFoundOrAccessDeniedException.forResource("customer_address");
        }
        if (outletId == null) {
            throw new IllegalArgumentException("outletId is required");
        }
        outlets.getOutlet(outletId, currentUser);
        return ApiResponse.success(serviceability.assess(id, outletId, addressId));
    }
}
