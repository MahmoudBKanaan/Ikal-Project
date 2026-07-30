package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.PublicCustomerCommentResponse;
import java.util.List;
import java.util.UUID;

/** Read boundary for customer comments that are eligible for anonymous public display. */
public interface PublicCustomerCommentQueryService {
    List<PublicCustomerCommentResponse> listApprovedForMenuItem(UUID menuItemId);
}
