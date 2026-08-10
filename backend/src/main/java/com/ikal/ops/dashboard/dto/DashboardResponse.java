package com.ikal.ops.dashboard.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Permission-filtered aggregate. A null module value means the module was not authorized. */
public record DashboardResponse(
        Instant generatedAt,
        DashboardScope scope,
        Map<String, Long> orderStages,
        Long unresolvedComplaints,
        Long openApplications,
        Long pendingHrRequests,
        Long unresolvedSecurityAlerts,
        List<QuickAction> quickActions) {

    public DashboardResponse {
        orderStages = orderStages == null ? null : Map.copyOf(orderStages);
        quickActions = List.copyOf(quickActions);
    }

    public record QuickAction(String code, String route, String requiredPermission) {
    }
}
