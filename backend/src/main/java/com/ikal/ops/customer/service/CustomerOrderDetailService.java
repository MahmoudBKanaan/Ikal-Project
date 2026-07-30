package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.CustomerOrderDetailResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CustomerOrderDetailService {
    CustomerOrderDetailResponse getOrder(UUID orderId, CurrentUser user);
}
