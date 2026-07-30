package com.ikal.ops.order.repository;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.order.dto.CustomerOrderSummary;
import com.ikal.ops.order.dto.CustomerOrderSearchQuery;
import java.util.UUID;

/** Read-only adapter used by customer self-service until the full Order repository is introduced. */
public interface CustomerOrderReadRepository {
    PageResponse<CustomerOrderSummary> searchByCustomerId(
            UUID ikalCompanyId, UUID customerId, CustomerOrderSearchQuery query);

    default PageResponse<CustomerOrderSummary> findByCustomerId(
            UUID ikalCompanyId, UUID customerId, PaginationRequest pagination) {
        return searchByCustomerId(
                ikalCompanyId, customerId, CustomerOrderSearchQuery.unfiltered(pagination));
    }
}
