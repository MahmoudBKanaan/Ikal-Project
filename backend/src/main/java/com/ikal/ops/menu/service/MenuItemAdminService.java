package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.ClarifyMenuItemsCommand;
import com.ikal.ops.menu.dto.MenuItemClarificationResponse;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface MenuItemAdminService {
    MenuItemClarificationResponse clarify(
            UUID sourceMenuItemId, ClarifyMenuItemsCommand command, CurrentUser user);

    MenuItemResponse markInactive(UUID menuItemId, String reason, CurrentUser user);
}
