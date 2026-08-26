package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CustomerManagementDetailService {
    ManagementCustomerSummary get(UUID customerId, CurrentUser user);
}
