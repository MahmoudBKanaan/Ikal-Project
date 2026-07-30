package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
import com.ikal.ops.customer.service.CustomerManagementAddressService;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerManagementAddressController {
    private final CustomerManagementAddressService addressService;

    public CustomerManagementAddressController(CustomerManagementAddressService addressService) {
        this.addressService = Objects.requireNonNull(addressService, "addressService is required");
    }

    @GetMapping("/{id}/addresses")
    @PreAuthorize("hasAuthority('customer.read')")
    public ApiResponse<List<ManagementCustomerAddressResponse>> list(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(addressService.list(id, currentUser));
    }
}
