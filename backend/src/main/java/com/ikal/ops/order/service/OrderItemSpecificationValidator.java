package com.ikal.ops.order.service;

import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;

/** Validates each order line's specification options and returns trusted snapshots. */
public interface OrderItemSpecificationValidator {
    List<ItemSpecificationValidationResult> validate(
            CreateOrderCommand command, CurrentUser user);
}
