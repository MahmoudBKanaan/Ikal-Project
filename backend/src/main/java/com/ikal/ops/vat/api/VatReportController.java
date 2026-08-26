package com.ikal.ops.vat.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.vat.dto.VatReportResponse;
import com.ikal.ops.vat.dto.GenerateVatReportRequest;
import com.ikal.ops.vat.service.VatManagementService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import io.swagger.v3.oas.annotations.Operation;

@RestController
@RequestMapping("/api/v1/vat/reports")
public class VatReportController {
    private final VatManagementService vat;

    public VatReportController(VatManagementService vat) {
        this.vat = Objects.requireNonNull(vat, "vat is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('vat.read')")
    @Operation(operationId = "searchVatReports")
    public ApiResponse<List<VatReportResponse>> list(CurrentUser user, @RequestParam UUID legalEntityId) {
        return ApiResponse.success(vat.listReports(legalEntityId, user));
    }

    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('vat.manage')")
    @Operation(operationId = "generateVatReport")
    public ApiResponse<VatReportResponse> generate(
            CurrentUser user,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody GenerateVatReportRequest request) {
        return ApiResponse.success(vat.generate(request.legalEntityId(), request.periodStart(), request.periodEnd(), user));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('vat.read')")
    @Operation(operationId = "getVatReport")
    public ApiResponse<VatReportResponse> get(CurrentUser user, @PathVariable UUID id) {
        return ApiResponse.success(vat.get(id, user));
    }

    @PostMapping("/{id}/finalize")
    @PreAuthorize("hasAuthority('vat.manage')")
    @Operation(operationId = "finalizeVatReport")
    public ApiResponse<VatReportResponse> finalize(CurrentUser user, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key) {
        return ApiResponse.success(vat.finalize(id, user));
    }
}
