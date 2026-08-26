package com.ikal.ops.menu.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.dto.ActivateMenuCategoryRequest;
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
@RequestMapping("/api/v1/menus/{id}/categories")
public class MenuCategoryManagementController {
    private final MenuCategoryManagementService service;

    public MenuCategoryManagementController(MenuCategoryManagementService service) {
        this.service = Objects.requireNonNull(service);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<List<MenuCategoryResponse>> searchMenuCategories(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID parentCategoryId,
            @RequestParam(required = false) MenuCategoryStatus status,
            @RequestParam(required = false) String query,
            CurrentUser user) {
        return ApiResponse.success(service.search(id, parentCategoryId, status, query, user));
    }

    @GetMapping("/{categoryId}")
    @PreAuthorize("hasAuthority('menu.read')")
    public ApiResponse<MenuCategoryResponse> getMenuCategory(
            @PathVariable UUID id, @PathVariable UUID categoryId, CurrentUser user) {
        return ApiResponse.success(requireMenu(id, service.get(categoryId, user)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuCategoryResponse> createMenuCategory(
            @PathVariable UUID id,
            @Valid @RequestBody CreateMenuCategoryRequest request,
            CurrentUser user) {
        return ApiResponse.success(service.create(request.boundToMenu(id), user));
    }

    @PatchMapping("/{categoryId}")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuCategoryResponse> updateMenuCategory(
            @PathVariable UUID id,
            @PathVariable UUID categoryId,
            @Valid @RequestBody UpdateMenuCategoryRequest request,
            CurrentUser user) {
        return ApiResponse.success(requireMenu(id, service.update(categoryId, request, user)));
    }

    @PostMapping("/reorder")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<List<MenuCategoryResponse>> reorderMenuCategories(
            @PathVariable UUID id,
            @Valid @RequestBody ReorderMenuCategoriesRequest request,
            CurrentUser user) {
        return ApiResponse.success(service.reorder(id, request, user));
    }

    @PostMapping("/{categoryId}/activate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuCategoryResponse> activateMenuCategory(
            @PathVariable UUID id, @PathVariable UUID categoryId,
            @Valid @RequestBody ActivateMenuCategoryRequest request,
            CurrentUser user) {
        return ApiResponse.success(requireMenu(id, service.activate(categoryId, request.version(), user)));
    }

    @PostMapping("/{categoryId}/deactivate")
    @PreAuthorize("hasAuthority('menu.manage')")
    public ApiResponse<MenuCategoryResponse> deactivateMenuCategory(
            @PathVariable UUID id,
            @PathVariable UUID categoryId,
            @Valid @RequestBody DeactivateMenuCategoryRequest request,
            CurrentUser user) {
        return ApiResponse.success(requireMenu(
                id, service.deactivate(categoryId, request.reason(), request.version(), user)));
    }

    private static MenuCategoryResponse requireMenu(UUID menuId, MenuCategoryResponse response) {
        if (!menuId.equals(response.menuId())) {
            throw NotFoundOrAccessDeniedException.forResource("menu_category");
        }
        return response;
    }
}
