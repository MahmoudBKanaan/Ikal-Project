package com.ikal.ops.order.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.order.dto.ManagementOrderSummary;
import com.ikal.ops.order.dto.OrderSearchQuery;
import com.ikal.ops.security.CurrentUser;

public interface ManagementOrderSearchService {
    PageResponse<ManagementOrderSummary> search(OrderSearchQuery query, CurrentUser user);
}
