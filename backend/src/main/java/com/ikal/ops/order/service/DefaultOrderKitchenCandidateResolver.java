package com.ikal.ops.order.service;

import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tenant-safe BrandKitchen candidate discovery; selection remains an explicit later decision. */
@Service
public class DefaultOrderKitchenCandidateResolver implements OrderKitchenCandidateResolver {
    private final KitchenRepository kitchenRepository;

    public DefaultOrderKitchenCandidateResolver(KitchenRepository kitchenRepository) {
        this.kitchenRepository = Objects.requireNonNull(
                kitchenRepository, "kitchenRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> resolveCandidates(
            UUID ikalCompanyId, UUID brandId, UUID outletId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        return kitchenRepository.findActiveBrandRoutingCandidates(
                        ikalCompanyId, brandId, outletId).stream()
                .map(Kitchen::getId)
                .toList();
    }
}
