package com.ikal.ops.order.service;

import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.repository.BrandKitchenRepository;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SKB order rule: kitchen availability and routing are rechecked by the backend. */
@Service
public class DefaultOrderKitchenAvailabilityValidator
        implements OrderKitchenAvailabilityValidator {
    private static final String UNAVAILABLE_MESSAGE = "Kitchen is unavailable";

    private final KitchenRepository kitchenRepository;
    private final BrandKitchenRepository brandKitchenRepository;

    public DefaultOrderKitchenAvailabilityValidator(
            KitchenRepository kitchenRepository,
            BrandKitchenRepository brandKitchenRepository) {
        this.kitchenRepository = Objects.requireNonNull(
                kitchenRepository, "kitchenRepository is required");
        this.brandKitchenRepository = Objects.requireNonNull(
                brandKitchenRepository, "brandKitchenRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public void validate(UUID ikalCompanyId, UUID brandId, UUID outletId, UUID kitchenId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        if (kitchenId == null) {
            return;
        }

        Kitchen kitchen = kitchenRepository.findAccessibleById(kitchenId)
                .orElseThrow(DefaultOrderKitchenAvailabilityValidator::unavailable);
        if (kitchen.getStatus() != KitchenStatus.ACTIVE
                || !kitchen.getIkalCompanyId().equals(ikalCompanyId)
                || (outletId != null && !kitchen.belongsToOutlet(outletId))) {
            throw unavailable();
        }

        BrandKitchen routing = brandKitchenRepository
                .findAccessibleByBrandIdAndKitchenId(brandId, kitchenId)
                .orElseThrow(DefaultOrderKitchenAvailabilityValidator::unavailable);
        if (routing.getStatus() != BrandKitchenStatus.ACTIVE) {
            throw unavailable();
        }
    }

    private static IllegalArgumentException unavailable() {
        return new IllegalArgumentException(UNAVAILABLE_MESSAGE);
    }
}
