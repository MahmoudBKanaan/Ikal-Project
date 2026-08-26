package com.ikal.ops.customer.service;

import com.ikal.ops.customer.dto.PublicMenuItemRatingFeedResponse;
import java.util.UUID;

public interface PublicCustomerRatingQueryService {
    PublicMenuItemRatingFeedResponse getForMenuItem(UUID menuItemId, String locale);
}
