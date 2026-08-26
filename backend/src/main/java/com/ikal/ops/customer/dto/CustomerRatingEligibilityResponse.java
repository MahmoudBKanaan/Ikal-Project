package com.ikal.ops.customer.dto;

import java.util.UUID;

public record CustomerRatingEligibilityResponse(
        boolean eligible,
        UUID orderId,
        UUID menuItemId,
        boolean alreadyRated) {}
