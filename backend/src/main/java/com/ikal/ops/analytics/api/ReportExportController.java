package com.ikal.ops.analytics.api;

import com.ikal.ops.analytics.dto.ReportExportResponse;
import com.ikal.ops.analytics.service.ReportExportService;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports/exports")
public class ReportExportController {
    private final ReportExportService exports;

    public ReportExportController(ReportExportService exports) {
        this.exports = exports;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('analytics.export','audit.export')")
    @Operation(operationId = "getReportExport")
    public ApiResponse<ReportExportResponse> getReportExport(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(exports.get(id, currentUser));
    }
}
