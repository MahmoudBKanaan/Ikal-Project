package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.CreateCustomerPrivacyRequestRequest;
import com.ikal.ops.customer.dto.CustomerPrivacyRequestResponse;
import com.ikal.ops.customer.dto.ResolvePrivacyRequestRequest;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface CustomerPrivacyRequestService {
    List<CustomerPrivacyRequestResponse> listOwn(CurrentUser user);

    CustomerPrivacyRequestResponse submitOwn(
            CreateCustomerPrivacyRequestRequest request, CurrentUser user);

    List<CustomerPrivacyRequestResponse> listForCustomer(UUID customerId, CurrentUser user);

    CustomerPrivacyRequestResponse getForCustomer(
            UUID customerId, UUID requestId, CurrentUser user);

    CustomerPrivacyRequestResponse resolve(
            UUID customerId, UUID requestId, ResolvePrivacyRequestRequest request, CurrentUser user);
}
