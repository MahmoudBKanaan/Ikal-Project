package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.dto.ActivateMenuRequest;
import com.ikal.ops.menu.dto.CreateMenuRequest;
import com.ikal.ops.menu.dto.DeactivateMenuRequest;
import com.ikal.ops.menu.dto.MenuResponse;
import com.ikal.ops.menu.dto.MenuSearchQuery;
import com.ikal.ops.menu.dto.UpdateMenuRequest;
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
@RequestMapping("/api/v1/menus")
public class MenuManagementController {
    private final MenuManagementService menus;

    public MenuManagementController(MenuManagementService menus) {
        this.menus = Objects.requireNonNull(menus, "menus is required");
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
    public ApiResponse<MenuResponse> activateMenu(
            @PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody ActivateMenuRequest request) {
        return ApiResponse.success(menus.activateMenu(id, request.version(), user));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuResponse> deactivateMenu(
            @PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody DeactivateMenuRequest request) {
        return ApiResponse.success(menus.deactivateMenu(id, request.reason(), request.version(), user));
    }
}
