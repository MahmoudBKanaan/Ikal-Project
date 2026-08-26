package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.menu.dto.BranchAvailabilityResponse;
import com.ikal.ops.menu.dto.SetBranchAvailabilityRequest;
import com.ikal.ops.menu.service.AvailabilityService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    @GetMapping("/{id}/availability")
    @Operation(operationId = "listItemAvailability")
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<List<BranchAvailabilityResponse>> listItemAvailability(
            @PathVariable UUID id,
            CurrentUser currentUser) {
        return ApiResponse.success(availabilityService.listItemAvailability(id, currentUser));
    }

    @PostMapping("/{id}/availability")
    @PreAuthorize("hasAuthority('menu.availability.manage')")
    public ApiResponse<BranchAvailabilityResponse> setAvailability(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody SetBranchAvailabilityRequest request) {
        return ApiResponse.success(
                availabilityService.setAvailability(request.toCommand(id), currentUser));
    }

    @PutMapping("/{id}/availability")
    @PreAuthorize("hasAuthority('menu.availability.manage')")
    public ApiResponse<BranchAvailabilityResponse> replaceAvailability(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody SetBranchAvailabilityRequest request) {
        return setAvailability(id, currentUser, request);
    }
}
