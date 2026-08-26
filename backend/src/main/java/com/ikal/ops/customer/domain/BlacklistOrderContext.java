package com.ikal.ops.customer.domain;

import com.ikal.ops.security.ScopeType;
import java.util.Objects;
import java.util.UUID;

/** Exact order dimensions used to evaluate a restriction case. No implicit inheritance. */
public record BlacklistOrderContext(
        UUID companyId,
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId,
        UUID salesChannelId) {

    public BlacklistOrderContext {
        Objects.requireNonNull(companyId, "companyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Objects.requireNonNull(salesChannelId, "salesChannelId is required");
    }

    public boolean matchesExactScope(ScopeType scopeType, UUID scopeId) {
        Objects.requireNonNull(scopeType, "scopeType is required");
        Objects.requireNonNull(scopeId, "scopeId is required");
        return switch (scopeType) {
            case IKAL_COMPANY -> companyId.equals(scopeId);
            case LEGAL_ENTITY -> legalEntityId != null && legalEntityId.equals(scopeId);
            case BRAND -> brandId.equals(scopeId);
            case OUTLET -> outletId != null && outletId.equals(scopeId);
            case KITCHEN -> kitchenId != null && kitchenId.equals(scopeId);
            case SALES_CHANNEL -> salesChannelId.equals(scopeId);
            case DEPARTMENT, SELF -> false;
        };
    }
}
