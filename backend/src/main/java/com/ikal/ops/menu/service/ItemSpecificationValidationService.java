package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface ItemSpecificationValidationService {
    ItemSpecificationValidationResult validateSelections(
            UUID menuItemId, List<UUID> selectedOptionIds, CurrentUser user);
}
