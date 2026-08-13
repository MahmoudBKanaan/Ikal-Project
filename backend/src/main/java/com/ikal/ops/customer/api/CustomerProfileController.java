package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerProfileResponse;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadGrant;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadRequest;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadResult;
import com.ikal.ops.customer.dto.UpdateCustomerProfileRequest;
import com.ikal.ops.customer.service.CustomerProfileImageService;
import com.ikal.ops.customer.service.CustomerProfileService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/profile")
public class CustomerProfileController {
    private final CustomerProfileService profileService;
    private final CustomerProfileImageService profileImageService;

    public CustomerProfileController(
            CustomerProfileService profileService,
            CustomerProfileImageService profileImageService) {
        this.profileService = Objects.requireNonNull(profileService, "profileService is required");
        this.profileImageService = Objects.requireNonNull(
                profileImageService, "profileImageService is required");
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

    @PostMapping("/image/upload-request")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerProfileImageUploadGrant> createProfileImageUploadRequest(
            CurrentUser currentUser,
            @Valid @RequestBody CustomerProfileImageUploadRequest request) {
        return ApiResponse.success(profileImageService.createUploadRequest(request, currentUser));
    }

    @PostMapping("/image/upload-request/{id}/complete")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerProfileImageUploadResult> completeProfileImageUpload(
            CurrentUser currentUser, @PathVariable UUID id) {
        return ApiResponse.success(profileImageService.complete(id, currentUser));
    }
}
