package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.dto.ClarifyMenuItemsRequest;
import com.ikal.ops.menu.dto.CreateMenuItemRequest;
import com.ikal.ops.menu.dto.DeactivateMenuItemRequest;
import com.ikal.ops.menu.dto.MenuItemClarificationResponse;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.MenuItemSearchQuery;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemRequest;
import com.ikal.ops.menu.service.MenuItemAdminService;
import com.ikal.ops.menu.service.MenuItemManagementService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/menu/items")
public class MenuItemAdminController {
    private final MenuItemAdminService adminService;
    private final MenuItemManagementService items;

    public MenuItemAdminController(
            MenuItemAdminService adminService, MenuItemManagementService items) {
        this.adminService = Objects.requireNonNull(adminService, "adminService is required");
        this.items = Objects.requireNonNull(items, "items is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<List<MenuItemResponse>> searchItems(
            CurrentUser user,
            @RequestParam UUID brandId,
            @RequestParam UUID menuId,
            @RequestParam(required = false) UUID menuCategoryId,
            @RequestParam(required = false) MenuItemStatus status,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(items.searchItems(
                new MenuItemSearchQuery(brandId, menuId, menuCategoryId, status, query), user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuItemResponse> createItem(
            CurrentUser user, @Valid @RequestBody CreateMenuItemRequest request) {
        return ApiResponse.success(items.createItem(request.toCommand(), user));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<MenuItemResponse> getItem(
            @PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(items.getItem(id, user));
    }

    @GetMapping("/{id}/preview")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<PublicMenuItemDetailResponse> previewMenuItem(
            @PathVariable UUID id, CurrentUser user) {
        String locale = com.ikal.ops.common.context.RequestContextHolder.get()
                .map(context -> context.locale())
                .orElse(com.ikal.ops.common.api.ApiMeta.DEFAULT_LOCALE);
        return ApiResponse.success(items.previewItem(id, locale, user));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuItemResponse> updateItem(
            @PathVariable UUID id,
            CurrentUser user,
            @Valid @RequestBody UpdateMenuItemRequest request) {
        return ApiResponse.success(items.updateItem(id, request.toCommand(), user));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuItemResponse> activateItem(
            @PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(items.activateItem(id, user));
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
