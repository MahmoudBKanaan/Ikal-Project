package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.security.CurrentUser;

public interface CustomerManagementSearchService {
    PageResponse<ManagementCustomerSummary> search(
            String query, CustomerStatus status, PaginationRequest pagination, CurrentUser user);
}
