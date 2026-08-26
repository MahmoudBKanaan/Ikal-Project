package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.CustomerReorderQuoteResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CustomerOrderReorderService {
    CustomerReorderQuoteResponse quote(UUID orderId, CurrentUser user);
}

