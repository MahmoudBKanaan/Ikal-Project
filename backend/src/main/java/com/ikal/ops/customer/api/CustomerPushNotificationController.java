package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerNotificationPreferencesResponse;
import com.ikal.ops.customer.dto.CustomerPushDeviceResponse;
import com.ikal.ops.customer.dto.RegisterCustomerPushDeviceRequest;
import com.ikal.ops.customer.dto.UpdateCustomerNotificationPreferencesRequest;
import com.ikal.ops.customer.service.CustomerPushNotificationSettingsService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer")
public class CustomerPushNotificationController {
    private final CustomerPushNotificationSettingsService service;

    public CustomerPushNotificationController(CustomerPushNotificationSettingsService service) {
        this.service = Objects.requireNonNull(service, "service is required");
    }

    @GetMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerNotificationPreferencesResponse> preferences(CurrentUser user) {
        return ApiResponse.success(service.get(user));
    }

    @PutMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerNotificationPreferencesResponse> updatePreferences(
            CurrentUser user, @Valid @RequestBody UpdateCustomerNotificationPreferencesRequest request) {
        return ApiResponse.success(service.update(request, user));
    }

    @PostMapping("/push-devices")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerPushDeviceResponse> register(
            CurrentUser user, @Valid @RequestBody RegisterCustomerPushDeviceRequest request) {
        return ApiResponse.success(service.register(request, user));
    }

    @DeleteMapping("/push-devices/{deviceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void unregister(CurrentUser user, @PathVariable UUID deviceId) {
        service.unregister(deviceId, user);
    }
}
