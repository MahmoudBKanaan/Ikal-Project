package com.ikal.ops.analytics.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ReportDtos {
    private ReportDtos() {}

    public record ParameterDefinition(
            String key, String type, boolean required, String labelEn, String labelAr,
            List<String> allowedValues) {}

    public record ReportDefinitionResponse(
            String code, String nameEn, String nameAr, String category,
            String requiredPermission, List<String> acceptedScopeTypes,
            List<ParameterDefinition> parameters, List<String> presentations,
            String drillDownPath, int maximumExportRows) {}

    public record ReportRunRequest(
            LocalDate dateFrom,
            LocalDate dateTo,
            UUID legalEntityId,
            UUID brandId,
            UUID outletId,
            UUID kitchenId,
            @Min(1) @Max(100) Integer limit) {
        public ReportRunRequest {
            limit = limit == null ? 50 : limit;
            if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
                throw new IllegalArgumentException("dateFrom must not be after dateTo");
            }
            if (dateFrom != null && dateTo != null && dateFrom.plusYears(1).isBefore(dateTo)) {
                throw new IllegalArgumentException("report date range must not exceed one year");
            }
        }
    }

    public record ReportMetric(
            String key, String labelEn, String labelAr, String value,
            String valueType, String currency) {}

    public record ReportSeriesPoint(String label, String value) {}
    public record ReportSeries(
            String key, String labelEn, String labelAr, List<ReportSeriesPoint> points) {}
    public record ReportTable(
            List<String> columns, List<Map<String, String>> rows, int totalRows, boolean truncated) {}
    public record ReportDrillDown(String labelEn, String labelAr, String path) {}

    public record ReportResultResponse(
            String code, String category, Instant generatedAt,
            LocalDate dateFrom, LocalDate dateTo, Map<String, UUID> scope,
            List<ReportMetric> cards, List<ReportSeries> series,
            ReportTable table, List<ReportDrillDown> drillDowns) {}
}
