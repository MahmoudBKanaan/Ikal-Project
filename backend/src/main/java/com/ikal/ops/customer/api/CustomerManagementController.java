package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.CustomerSummary;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.customer.service.CustomerManagementDetailService;
import com.ikal.ops.customer.service.CustomerManagementSearchService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerManagementController {
  private final CustomerManagementSearchService searchService;
  private final CustomerManagementDetailService detailService;

  public CustomerManagementController(
      CustomerManagementSearchService searchService,
      CustomerManagementDetailService detailService) {
    this.searchService = Objects.requireNonNull(searchService, "searchService is required");
    this.detailService = Objects.requireNonNull(detailService, "detailService is required");
  }

  @GetMapping
  @PreAuthorize("hasAuthority('customer.read')")
  @Operation(operationId = "searchCustomers")
  public ApiResponse<PageResponse<CustomerSummary>> searchCustomers(
      CurrentUser currentUser,
      @RequestParam(required = false) String query,
      @RequestParam(required = false) CustomerStatus status,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sortBy,
      @RequestParam(required = false) String sortDirection) {
    return ApiResponse.success(
        searchService.search(
            query, status, PaginationRequest.of(page, size), sortBy, sortDirection, currentUser));
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAuthority('customer.read')")
  @Operation(operationId = "getCustomer")
  public ApiResponse<ManagementCustomerSummary> get(
      @PathVariable UUID id, CurrentUser currentUser) {
    return ApiResponse.success(detailService.get(id, currentUser));
  }
}
