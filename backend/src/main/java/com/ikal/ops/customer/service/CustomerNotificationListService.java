package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.notification.dto.CustomerNotificationSummary;
import com.ikal.ops.security.CurrentUser;

public interface CustomerNotificationListService {
    PageResponse<CustomerNotificationSummary> list(PaginationRequest pagination, CurrentUser user);
}
