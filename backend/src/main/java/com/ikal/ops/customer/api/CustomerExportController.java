package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerExportDownloadResponse;
import com.ikal.ops.customer.dto.CustomerExportJobResponse;
import com.ikal.ops.customer.dto.CustomerExportRequest;
import com.ikal.ops.customer.service.CustomerExportService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers/exports")
public class CustomerExportController {
  private final CustomerExportService exports;

  public CustomerExportController(CustomerExportService exports) {
    this.exports = exports;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize("hasAuthority('customer.export')")
  @Operation(operationId = "createCustomerExport")
  public ApiResponse<CustomerExportJobResponse> createCustomerExport(
      @Valid @RequestBody CustomerExportRequest request,
      @RequestHeader("Idempotency-Key") String idempotencyKey,
      CurrentUser user) {
    return ApiResponse.success(exports.create(request, idempotencyKey, user));
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAuthority('customer.export')")
  @Operation(operationId = "getCustomerExport")
  public ApiResponse<CustomerExportJobResponse> getCustomerExport(
      @PathVariable UUID id, CurrentUser user) {
    return ApiResponse.success(exports.get(id, user));
  }

  @PostMapping("/{id}/download")
  @PreAuthorize("hasAuthority('customer.export')")
  @Operation(operationId = "downloadCustomerExport")
  public ApiResponse<CustomerExportDownloadResponse> downloadCustomerExport(
      @PathVariable UUID id, CurrentUser user) {
    return ApiResponse.success(exports.download(id, user));
  }
}
