package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.dto.CreateCustomerRatingCommand;
import com.ikal.ops.security.CurrentUser;

public interface CustomerRatingService {
    CustomerRating create(CreateCustomerRatingCommand command, CurrentUser user);
}
