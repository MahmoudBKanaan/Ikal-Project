package com.ikal.ops.dashboard.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Permission-filtered aggregate. A null module value means the module was not authorized. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DashboardResponse(
        Instant generatedAt,
        DashboardScope scope,
        Map<String, Long> orderStages,
        Long unresolvedComplaints,
        Long openApplications,
        Long pendingHrRequests,
        Long inventoryItems,
        FinanceAggregate finance,
        Long unresolvedSecurityAlerts,
        List<QuickAction> quickActions) {

    public DashboardResponse {
        orderStages = orderStages == null ? null : Map.copyOf(orderStages);
        quickActions = List.copyOf(quickActions);
    }

    public record QuickAction(String code, String route, String requiredPermission) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FinanceAggregate(
            Long purchaseOrders,
            Long payrollRuns,
            Long unpostedJournals) {
    }
}
