package com.ikal.ops.order.service;

import com.ikal.ops.menu.domain.BranchAvailability;
import com.ikal.ops.menu.repository.BranchAvailabilityRepository;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.repository.OutletRepository;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SKB order rule: outlet availability is rechecked authoritatively by the backend. */
@Service
public class DefaultOrderOutletAvailabilityValidator implements OrderOutletAvailabilityValidator {
    private static final String OUTLET_UNAVAILABLE = "Outlet is unavailable";
    private static final String ITEM_UNAVAILABLE = "Menu item is unavailable at outlet";

    private final OutletRepository outletRepository;
    private final BranchAvailabilityRepository availabilityRepository;

    public DefaultOrderOutletAvailabilityValidator(
            OutletRepository outletRepository,
            BranchAvailabilityRepository availabilityRepository) {
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
        this.availabilityRepository = Objects.requireNonNull(
                availabilityRepository, "availabilityRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public void validate(UUID ikalCompanyId, CreateOrderCommand command) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(command, "command is required");
        validateRouting(ikalCompanyId, command.brandId(), command.outletId());
        if (command.outletId() == null) {
            return;
        }

        Set<UUID> menuItemIds = new LinkedHashSet<>();
        for (CreateOrderItemCommand item : command.items()) {
            menuItemIds.add(item.menuItemId());
        }
        for (UUID menuItemId : menuItemIds) {
            BranchAvailability availability = availabilityRepository
                    .findAccessibleByMenuItemIdAndOutletId(menuItemId, command.outletId())
                    .orElseThrow(DefaultOrderOutletAvailabilityValidator::itemUnavailable);
            if (!availability.isAvailable()) {
                throw itemUnavailable();
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void validateRouting(UUID ikalCompanyId, UUID brandId, UUID outletId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        if (outletId == null) {
            return;
        }
        Outlet outlet = outletRepository.findAccessibleById(outletId)
                .orElseThrow(DefaultOrderOutletAvailabilityValidator::outletUnavailable);
        if (outlet.getStatus() != OutletStatus.ACTIVE
                || !outlet.getIkalCompanyId().equals(ikalCompanyId)
                || !outlet.getBrandId().equals(brandId)) {
            throw outletUnavailable();
        }
    }

    private static IllegalArgumentException outletUnavailable() {
        return new IllegalArgumentException(OUTLET_UNAVAILABLE);
    }

    private static IllegalArgumentException itemUnavailable() {
        return new IllegalArgumentException(ITEM_UNAVAILABLE);
    }
}
