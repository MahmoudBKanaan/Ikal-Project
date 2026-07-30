package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import com.ikal.ops.security.CurrentUser;

public interface CustomerComplaintListService {
    PageResponse<CustomerComplaintSummary> list(PaginationRequest pagination, CurrentUser user);
}
