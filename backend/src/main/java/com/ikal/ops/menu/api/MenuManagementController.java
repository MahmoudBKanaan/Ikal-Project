package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.dto.CreateMenuItemRequest;
import com.ikal.ops.menu.dto.CreateMenuRequest;
import com.ikal.ops.menu.dto.DeactivateMenuRequest;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.MenuItemSearchQuery;
import com.ikal.ops.menu.dto.MenuResponse;
import com.ikal.ops.menu.dto.MenuSearchQuery;
import com.ikal.ops.menu.dto.UpdateMenuRequest;
import com.ikal.ops.menu.dto.UpdateMenuItemRequest;
import com.ikal.ops.menu.service.MenuItemManagementService;
import com.ikal.ops.menu.service.MenuManagementService;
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
@RequestMapping("/api/v1/menu")
public class MenuManagementController {
    private final MenuManagementService menus;
    private final MenuItemManagementService items;

    public MenuManagementController(
            MenuManagementService menus, MenuItemManagementService items) {
        this.menus = Objects.requireNonNull(menus, "menus is required");
        this.items = Objects.requireNonNull(items, "items is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<List<MenuResponse>> searchMenus(
            CurrentUser user,
            @RequestParam UUID brandId,
            @RequestParam(required = false) MenuStatus status,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(menus.searchMenus(new MenuSearchQuery(brandId, status, query), user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuResponse> createMenu(
            CurrentUser user, @Valid @RequestBody CreateMenuRequest request) {
        return ApiResponse.success(menus.createMenu(request.toCommand(), user));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<MenuResponse> getMenu(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(menus.getMenu(id, user));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuResponse> updateMenu(
            @PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody UpdateMenuRequest request) {
        return ApiResponse.success(menus.updateMenu(id, request.toCommand(), user));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuResponse> activateMenu(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(menus.activateMenu(id, user));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuResponse> deactivateMenu(
            @PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody DeactivateMenuRequest request) {
        return ApiResponse.success(menus.deactivateMenu(id, request.reason(), user));
    }

    @GetMapping("/items")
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

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuItemResponse> createItem(
            CurrentUser user, @Valid @RequestBody CreateMenuItemRequest request) {
        return ApiResponse.success(items.createItem(request.toCommand(), user));
    }

    @GetMapping("/items/{id}")
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<MenuItemResponse> getItem(
            @PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(items.getItem(id, user));
    }

    @PatchMapping("/items/{id}")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuItemResponse> updateItem(
            @PathVariable UUID id,
            CurrentUser user,
            @Valid @RequestBody UpdateMenuItemRequest request) {
        return ApiResponse.success(items.updateItem(id, request.toCommand(), user));
    }

    @PostMapping("/items/{id}/activate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuItemResponse> activateItem(
            @PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(items.activateItem(id, user));
    }
}
