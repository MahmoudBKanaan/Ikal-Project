package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ManagementOrderDetailService {
    ManagementOrderDetail getOrder(UUID orderId, CurrentUser user);
}
