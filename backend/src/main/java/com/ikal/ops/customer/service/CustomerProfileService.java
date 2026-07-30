package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.CustomerProfileResponse;
import com.ikal.ops.customer.dto.UpdateCustomerProfileRequest;
import com.ikal.ops.security.CurrentUser;

public interface CustomerProfileService {
    CustomerProfileResponse get(CurrentUser user);

    CustomerProfileResponse update(UpdateCustomerProfileRequest request, CurrentUser user);
}
