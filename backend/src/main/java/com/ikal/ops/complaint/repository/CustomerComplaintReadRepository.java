package com.ikal.ops.complaint.repository;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import java.util.UUID;

/** Customer-owned complaint read boundary used before the full Complaint aggregate is introduced. */
public interface CustomerComplaintReadRepository {
    PageResponse<CustomerComplaintSummary> findByCustomerId(
            UUID customerId, PaginationRequest pagination);
}
