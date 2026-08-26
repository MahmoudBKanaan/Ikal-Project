package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerRatingEligibilityResponse;
import com.ikal.ops.customer.service.CustomerRatingService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/rating-eligibility")
public class CustomerRatingEligibilityController {
    private final CustomerRatingService ratingService;

    public CustomerRatingEligibilityController(CustomerRatingService ratingService) {
        this.ratingService = Objects.requireNonNull(ratingService, "ratingService is required");
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerRatingEligibilityResponse> eligibility(
            @RequestParam UUID menuItemId, CurrentUser currentUser) {
        return ApiResponse.success(ratingService.eligibility(menuItemId, currentUser));
    }
}
