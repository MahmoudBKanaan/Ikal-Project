package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CreateCustomerRatingRequest;
import com.ikal.ops.customer.dto.CustomerRatingResponse;
import com.ikal.ops.customer.service.CustomerRatingService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/orders")
public class CustomerRatingController {
    private final CustomerRatingService ratingService;

    public CustomerRatingController(CustomerRatingService ratingService) {
        this.ratingService = Objects.requireNonNull(ratingService, "ratingService is required");
    }

    @PostMapping("/{id}/rating")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerRatingResponse> create(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody CreateCustomerRatingRequest request) {
        return ApiResponse.success(CustomerRatingResponse.from(
                ratingService.create(request.toCommand(id), currentUser)));
    }
}
