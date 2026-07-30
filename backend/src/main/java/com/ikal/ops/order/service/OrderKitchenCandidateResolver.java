package com.ikal.ops.order.service;

import java.util.List;
import java.util.UUID;

/** Returns active kitchens linked to an order brand through {@code BrandKitchen}. */
public interface OrderKitchenCandidateResolver {
    List<UUID> resolveCandidates(UUID ikalCompanyId, UUID brandId, UUID outletId);
}
