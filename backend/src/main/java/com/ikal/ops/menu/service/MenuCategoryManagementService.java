package com.ikal.ops.menu.service;

import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.dto.CreateMenuCategoryRequest;
import com.ikal.ops.menu.dto.MenuCategoryResponse;
import com.ikal.ops.menu.dto.ReorderMenuCategoriesRequest;
import com.ikal.ops.menu.dto.UpdateMenuCategoryRequest;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface MenuCategoryManagementService {
    List<MenuCategoryResponse> search(
            UUID menuId, UUID parentCategoryId, MenuCategoryStatus status, String query, CurrentUser user);

    MenuCategoryResponse get(UUID categoryId, CurrentUser user);

    MenuCategoryResponse create(CreateMenuCategoryRequest request, CurrentUser user);

    MenuCategoryResponse update(UUID categoryId, UpdateMenuCategoryRequest request, CurrentUser user);

    List<MenuCategoryResponse> reorder(
            UUID menuId, ReorderMenuCategoriesRequest request, CurrentUser user);

    MenuCategoryResponse activate(UUID categoryId, Long version, CurrentUser user);

    MenuCategoryResponse deactivate(UUID categoryId, String reason, Long version, CurrentUser user);
}
