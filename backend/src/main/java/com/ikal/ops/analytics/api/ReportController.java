package com.ikal.ops.analytics.api;

import static com.ikal.ops.analytics.dto.ReportDtos.*;

import com.ikal.ops.analytics.dto.ReportExportResponse;
import com.ikal.ops.analytics.service.ReportExportService;
import com.ikal.ops.analytics.service.ReportQueryService;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {
    private final ReportQueryService reports;
    private final ReportExportService exports;

    public ReportController(ReportQueryService reports, ReportExportService exports) {
        this.reports = reports;
        this.exports = exports;
    }

    @GetMapping("/definitions")
    @PreAuthorize("hasAuthority('analytics.read')")
    public ApiResponse<List<ReportDefinitionResponse>> reportDefinitions(
            CurrentUser user,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) UUID kitchenId) {
        return ApiResponse.success(reports.definitions(
                user, legalEntityId, brandId, outletId, kitchenId));
    }

    @PostMapping("/{code}/run")
    @PreAuthorize("hasAuthority('analytics.read')")
    public ApiResponse<ReportResultResponse> runReport(
            CurrentUser user, @PathVariable String code,
            @Valid @RequestBody ReportRunRequest request) {
        return ApiResponse.success(reports.run(code, request, user));
    }

    @PostMapping("/{code}/exports")
    @PreAuthorize("hasAuthority('analytics.read') and hasAuthority('analytics.export')")
    public ApiResponse<ReportExportResponse> exportReport(
            CurrentUser user, @PathVariable String code,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ReportRunRequest request) {
        ReportResultResponse result = reports.run(code, request, user);
        if (result.table().rows().size() > reports.maximumExportRows(code)) {
            throw new IllegalArgumentException("report export exceeds the bounded row limit");
        }
        return ApiResponse.success(exports.createAggregate(
                code, result.table().columns(), result.table().rows(),
                "analytics.export", idempotencyKey, reports.requiredScope(request, user), user));
    }
}
