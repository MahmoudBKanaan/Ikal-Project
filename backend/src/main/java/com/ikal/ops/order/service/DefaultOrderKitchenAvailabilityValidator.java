package com.ikal.ops.order.service;

import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.kitchen.repository.BrandKitchenRepository;
import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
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
    private final OutletRepository outletRepository;
    private final BrandKitchenRepository legacyBrandKitchenRepository;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultOrderKitchenAvailabilityValidator(
            KitchenRepository kitchenRepository,
            OutletRepository outletRepository) {
        this.kitchenRepository = Objects.requireNonNull(
                kitchenRepository, "kitchenRepository is required");
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
        this.legacyBrandKitchenRepository = null;
    }

    DefaultOrderKitchenAvailabilityValidator(KitchenRepository kitchenRepository,
            BrandKitchenRepository legacyBrandKitchenRepository) {
        this.kitchenRepository = Objects.requireNonNull(kitchenRepository);
        this.outletRepository = null;
        this.legacyBrandKitchenRepository = Objects.requireNonNull(legacyBrandKitchenRepository);
    }

    @Override
    @Transactional(readOnly = true)
    public void validate(UUID ikalCompanyId, UUID brandId, UUID outletId, UUID kitchenId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        if (legacyBrandKitchenRepository != null && kitchenId == null) return;
        Objects.requireNonNull(kitchenId, "kitchenId is required");

        Kitchen kitchen = kitchenRepository.findAccessibleById(kitchenId)
                .orElseThrow(DefaultOrderKitchenAvailabilityValidator::unavailable);
        if (kitchen.getStatus() != KitchenStatus.ACTIVE
                || !kitchen.getIkalCompanyId().equals(ikalCompanyId)
                || (outletId != null && !kitchen.belongsToOutlet(outletId))) {
            throw unavailable();
        }

        if (outletRepository == null) {
            var routing = legacyBrandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, kitchenId)
                    .orElseThrow(DefaultOrderKitchenAvailabilityValidator::unavailable);
            if (routing.getStatus() != BrandKitchenStatus.ACTIVE) throw unavailable();
            return;
        }
        Objects.requireNonNull(outletId, "outletId is required");
        Outlet outlet = outletRepository.findAccessibleById(outletId)
                .orElseThrow(DefaultOrderKitchenAvailabilityValidator::unavailable);
        if (!outlet.belongsToIkalCompany(ikalCompanyId) || !outlet.getBrandId().equals(brandId)) {
            throw unavailable();
        }
    }

    private static IllegalArgumentException unavailable() {
        return new IllegalArgumentException(UNAVAILABLE_MESSAGE);
    }
}
