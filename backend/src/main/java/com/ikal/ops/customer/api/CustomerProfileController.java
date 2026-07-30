package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerProfileResponse;
import com.ikal.ops.customer.dto.UpdateCustomerProfileRequest;
import com.ikal.ops.customer.service.CustomerProfileService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/profile")
public class CustomerProfileController {
    private final CustomerProfileService profileService;

    public CustomerProfileController(CustomerProfileService profileService) {
        this.profileService = Objects.requireNonNull(profileService, "profileService is required");
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerProfileResponse> getProfile(CurrentUser currentUser) {
        return ApiResponse.success(profileService.get(currentUser));
    }

    @PatchMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerProfileResponse> updateProfile(
            CurrentUser currentUser,
            @Valid @RequestBody UpdateCustomerProfileRequest request) {
        return ApiResponse.success(profileService.update(request, currentUser));
    }
}
