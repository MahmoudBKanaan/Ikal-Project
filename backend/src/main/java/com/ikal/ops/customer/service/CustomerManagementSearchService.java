package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.CustomerSummary;
import com.ikal.ops.security.CurrentUser;

public interface CustomerManagementSearchService {
  PageResponse<CustomerSummary> search(
      String query,
      CustomerStatus status,
      PaginationRequest pagination,
      String sortBy,
      String sortDirection,
      CurrentUser user);
}
