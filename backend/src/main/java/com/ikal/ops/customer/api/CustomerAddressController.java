package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.dto.CreateCustomerAddressRequest;
import com.ikal.ops.customer.dto.CustomerAddressResponse;
import com.ikal.ops.customer.dto.UpdateCustomerAddressRequest;
import com.ikal.ops.customer.service.CustomerAddressService;
import com.ikal.ops.customer.service.LocationCatalogueService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
    private final LocationCatalogueService locations;

    public CustomerAddressController(CustomerAddressService addressService) {
        this(addressService, null);
    }

    @Autowired
    public CustomerAddressController(
            CustomerAddressService addressService, LocationCatalogueService locations) {
        this.addressService = Objects.requireNonNull(addressService, "addressService is required");
        this.locations = locations;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<CustomerAddressResponse>> list(CurrentUser currentUser) {
        return ApiResponse.success(addressService.list(currentUser).stream()
                .map(this::toResponse)
                .toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerAddressResponse> create(
            CurrentUser currentUser, @Valid @RequestBody CreateCustomerAddressRequest request) {
        return ApiResponse.success(toResponse(
                addressService.create(request.toCommand(), currentUser)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerAddressResponse> update(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpdateCustomerAddressRequest request) {
        return ApiResponse.success(toResponse(
                addressService.update(id, request.toCommand(), currentUser)));
    }

    @PostMapping("/{id}/default")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerAddressResponse> makeDefault(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(toResponse(addressService.makeDefault(id, currentUser)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void delete(@PathVariable UUID id, CurrentUser currentUser) {
        addressService.delete(id, currentUser);
    }

    private CustomerAddressResponse toResponse(CustomerAddress address) {
        String locale = RequestContextHolder.get()
                .map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
        if (locations == null || !address.isResolvedForDelivery()) {
            return CustomerAddressResponse.from(address, locale, null, null);
        }
        return CustomerAddressResponse.from(
                address,
                locale,
                locations.requireActiveCity(address.getCityId()),
                locations.requireActiveNeighborhood(address.getNeighborhoodId()));
    }
}
