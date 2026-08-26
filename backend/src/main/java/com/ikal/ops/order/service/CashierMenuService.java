package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.CashierMenuResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CashierMenuService {
    CashierMenuResponse getMenu(
            UUID brandId, UUID outletId, String locale, CurrentUser user);
}
