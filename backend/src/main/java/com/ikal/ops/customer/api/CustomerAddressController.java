package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CreateCustomerAddressRequest;
import com.ikal.ops.customer.dto.CustomerAddressResponse;
import com.ikal.ops.customer.dto.UpdateCustomerAddressRequest;
import com.ikal.ops.customer.service.CustomerAddressService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/addresses")
public class CustomerAddressController {
    private final CustomerAddressService addressService;

    public CustomerAddressController(CustomerAddressService addressService) {
        this.addressService = Objects.requireNonNull(addressService, "addressService is required");
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<CustomerAddressResponse>> list(CurrentUser currentUser) {
        return ApiResponse.success(addressService.list(currentUser).stream()
                .map(CustomerAddressResponse::from)
                .toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerAddressResponse> create(
            CurrentUser currentUser, @Valid @RequestBody CreateCustomerAddressRequest request) {
        return ApiResponse.success(CustomerAddressResponse.from(
                addressService.create(request.toCommand(), currentUser)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerAddressResponse> update(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpdateCustomerAddressRequest request) {
        return ApiResponse.success(CustomerAddressResponse.from(
                addressService.update(id, request.toCommand(), currentUser)));
    }
}
