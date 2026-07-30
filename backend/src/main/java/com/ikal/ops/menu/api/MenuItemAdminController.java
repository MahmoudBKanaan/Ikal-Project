package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.menu.dto.ClarifyMenuItemsRequest;
import com.ikal.ops.menu.dto.DeactivateMenuItemRequest;
import com.ikal.ops.menu.dto.MenuItemClarificationResponse;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.service.MenuItemAdminService;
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
public class MenuItemAdminController {
    private final MenuItemAdminService adminService;

    public MenuItemAdminController(MenuItemAdminService adminService) {
        this.adminService = Objects.requireNonNull(adminService, "adminService is required");
    }

    @PostMapping("/{id}/clarifications")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuItemClarificationResponse> clarify(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody ClarifyMenuItemsRequest request) {
        return ApiResponse.success(adminService.clarify(id, request.toCommand(), currentUser));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuItemResponse> markInactive(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody DeactivateMenuItemRequest request) {
        return ApiResponse.success(adminService.markInactive(id, request.reason(), currentUser));
    }
}
