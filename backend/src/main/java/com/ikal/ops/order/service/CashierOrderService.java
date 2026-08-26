package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.CashierOrderResponse;
import com.ikal.ops.order.dto.CreateCashierOrderRequest;
import com.ikal.ops.security.CurrentUser;

public interface CashierOrderService {
    CashierOrderResponse create(
            CreateCashierOrderRequest request, String idempotencyKey, CurrentUser user);
}
