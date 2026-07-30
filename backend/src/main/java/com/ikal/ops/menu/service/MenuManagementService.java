package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.CreateMenuCommand;
import com.ikal.ops.menu.dto.MenuResponse;
import com.ikal.ops.menu.dto.MenuSearchQuery;
import com.ikal.ops.menu.dto.UpdateMenuCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface MenuManagementService {
    MenuResponse createMenu(CreateMenuCommand command, CurrentUser user);

    MenuResponse updateMenu(UUID id, UpdateMenuCommand command, CurrentUser user);

    MenuResponse activateMenu(UUID id, CurrentUser user);

    MenuResponse deactivateMenu(UUID id, String reason, CurrentUser user);

    MenuResponse getMenu(UUID id, CurrentUser user);

    List<MenuResponse> searchMenus(MenuSearchQuery query, CurrentUser user);
}
