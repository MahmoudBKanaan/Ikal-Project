package com.ikal.ops.order.service;

import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;

/** Validates each order line's modifier selections and returns trusted server snapshots. */
public interface OrderModifierSelectionValidator {
    List<ModifierValidationResult> validate(CreateOrderCommand command, CurrentUser user);
}
