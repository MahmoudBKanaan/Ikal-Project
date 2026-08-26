package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.dto.CreateCustomerRatingCommand;
import com.ikal.ops.customer.dto.CustomerRatingEligibilityResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CustomerRatingService {
    CustomerRating create(CreateCustomerRatingCommand command, CurrentUser user);

    CustomerRatingEligibilityResponse eligibility(UUID menuItemId, CurrentUser user);
}
