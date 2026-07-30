package com.ikal.ops.complaint.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.dto.ManagementComplaintSearchCriteria;
import com.ikal.ops.complaint.dto.ManagementComplaintSummary;
import com.ikal.ops.security.CurrentUser;

public interface ManagementComplaintSearchService {
    PageResponse<ManagementComplaintSummary> search(
            ManagementComplaintSearchCriteria criteria,
            PaginationRequest pagination,
            CurrentUser user);
}
