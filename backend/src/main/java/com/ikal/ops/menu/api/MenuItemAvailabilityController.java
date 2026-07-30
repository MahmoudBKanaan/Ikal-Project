package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.menu.dto.BranchAvailabilityResponse;
import com.ikal.ops.menu.dto.SetBranchAvailabilityRequest;
import com.ikal.ops.menu.service.AvailabilityService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/menu/items")
public class MenuItemAvailabilityController {
    private final AvailabilityService availabilityService;

    public MenuItemAvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = Objects.requireNonNull(
                availabilityService, "availabilityService is required");
    }

    @PostMapping("/{id}/availability")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<BranchAvailabilityResponse> setAvailability(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody SetBranchAvailabilityRequest request) {
        return ApiResponse.success(
                availabilityService.setAvailability(request.toCommand(id), currentUser));
    }
}
