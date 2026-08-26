package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.CustomerPaymentResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CustomerPaymentQueryService {
    CustomerPaymentResponse getLatestPayment(UUID orderId, CurrentUser user);
}
