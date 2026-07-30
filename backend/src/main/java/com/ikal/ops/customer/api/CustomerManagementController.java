package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.customer.service.CustomerManagementSearchService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerManagementController {
    private final CustomerManagementSearchService searchService;

    public CustomerManagementController(CustomerManagementSearchService searchService) {
        this.searchService = Objects.requireNonNull(searchService, "searchService is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('customer.read')")
    public ApiResponse<PageResponse<ManagementCustomerSummary>> search(
            CurrentUser currentUser,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) CustomerStatus status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(searchService.search(
                query, status, PaginationRequest.of(page, size), currentUser));
    }
}
