package com.ikal.ops.dashboard.dto;

import java.util.UUID;

public record DashboardScope(
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId) {
}
