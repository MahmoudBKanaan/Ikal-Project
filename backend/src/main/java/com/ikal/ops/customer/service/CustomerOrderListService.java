package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.order.dto.CustomerOrderSummary;
import com.ikal.ops.order.dto.CustomerOrderSearchQuery;
import com.ikal.ops.security.CurrentUser;

public interface CustomerOrderListService {
    PageResponse<CustomerOrderSummary> search(CustomerOrderSearchQuery query, CurrentUser user);

    default PageResponse<CustomerOrderSummary> list(
            PaginationRequest pagination, CurrentUser user) {
        return search(CustomerOrderSearchQuery.unfiltered(pagination), user);
    }
}
