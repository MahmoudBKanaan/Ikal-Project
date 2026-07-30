package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface CustomerManagementAddressService {
    List<ManagementCustomerAddressResponse> list(UUID customerId, CurrentUser user);
}
