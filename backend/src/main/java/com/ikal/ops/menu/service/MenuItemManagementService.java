package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.CreateMenuItemCommand;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.MenuItemSearchQuery;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface MenuItemManagementService {
    MenuItemResponse createItem(CreateMenuItemCommand command, CurrentUser user);

    MenuItemResponse getItem(UUID id, CurrentUser user);

    MenuItemResponse updateItem(UUID id, UpdateMenuItemCommand command, CurrentUser user);

    MenuItemResponse activateItem(UUID id, CurrentUser user);

    PublicMenuItemDetailResponse previewItem(UUID id, String locale, CurrentUser user);

    List<MenuItemResponse> searchItems(MenuItemSearchQuery query, CurrentUser user);
}
