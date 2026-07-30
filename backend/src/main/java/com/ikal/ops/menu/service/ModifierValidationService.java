package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface ModifierValidationService {
    ModifierValidationResult validateSelections(
            UUID menuItemId, List<UUID> selectedModifierIds, CurrentUser user);
}
