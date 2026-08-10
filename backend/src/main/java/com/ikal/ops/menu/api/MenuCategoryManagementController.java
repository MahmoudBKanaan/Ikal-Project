package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.dto.CreateMenuCategoryRequest;
import com.ikal.ops.menu.dto.DeactivateMenuCategoryRequest;
import com.ikal.ops.menu.dto.MenuCategoryResponse;
import com.ikal.ops.menu.dto.ReorderMenuCategoriesRequest;
import com.ikal.ops.menu.dto.UpdateMenuCategoryRequest;
import com.ikal.ops.menu.service.MenuCategoryManagementService;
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
@RequestMapping("/api/v1/menu/categories")
public class MenuCategoryManagementController {
    private final MenuCategoryManagementService service;

    public MenuCategoryManagementController(MenuCategoryManagementService service) {
        this.service = Objects.requireNonNull(service);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<List<MenuCategoryResponse>> search(
            @RequestParam UUID menuId,
            @RequestParam(required = false) UUID parentCategoryId,
            @RequestParam(required = false) MenuCategoryStatus status,
            @RequestParam(required = false) String query,
            CurrentUser user) {
        return ApiResponse.success(service.search(menuId, parentCategoryId, status, query, user));
    }

    @GetMapping("/{categoryId}")
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<MenuCategoryResponse> get(@PathVariable UUID categoryId, CurrentUser user) {
        return ApiResponse.success(service.get(categoryId, user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuCategoryResponse> create(
            @Valid @RequestBody CreateMenuCategoryRequest request, CurrentUser user) {
        return ApiResponse.success(service.create(request, user));
    }

    @PatchMapping("/{categoryId}")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuCategoryResponse> update(
            @PathVariable UUID categoryId,
            @Valid @RequestBody UpdateMenuCategoryRequest request,
            CurrentUser user) {
        return ApiResponse.success(service.update(categoryId, request, user));
    }

    @PostMapping("/reorder")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<List<MenuCategoryResponse>> reorder(
            @RequestParam UUID menuId,
            @Valid @RequestBody ReorderMenuCategoriesRequest request,
            CurrentUser user) {
        return ApiResponse.success(service.reorder(menuId, request, user));
    }

    @PostMapping("/{categoryId}/activate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuCategoryResponse> activate(@PathVariable UUID categoryId, CurrentUser user) {
        return ApiResponse.success(service.activate(categoryId, user));
    }

    @PostMapping("/{categoryId}/deactivate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuCategoryResponse> deactivate(
            @PathVariable UUID categoryId,
            @Valid @RequestBody DeactivateMenuCategoryRequest request,
            CurrentUser user) {
        return ApiResponse.success(service.deactivate(categoryId, request.reason(), user));
    }
}
