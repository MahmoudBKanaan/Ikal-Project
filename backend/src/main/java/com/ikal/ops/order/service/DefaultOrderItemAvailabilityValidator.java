package com.ikal.ops.order.service;

import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SKB order rule: frontend availability is never trusted at order creation time. */
@Service
public class DefaultOrderItemAvailabilityValidator implements OrderItemAvailabilityValidator {
    private static final String UNAVAILABLE_MESSAGE = "Menu item is unavailable";

    private final MenuItemRepository itemRepository;
    private final MenuRepository menuRepository;

    public DefaultOrderItemAvailabilityValidator(
            MenuItemRepository itemRepository,
            MenuRepository menuRepository) {
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.menuRepository = Objects.requireNonNull(menuRepository, "menuRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public void validate(UUID ikalCompanyId, CreateOrderCommand command) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(command, "command is required");

        Set<UUID> menuItemIds = new LinkedHashSet<>();
        for (CreateOrderItemCommand item : command.items()) {
            menuItemIds.add(item.menuItemId());
        }
        Set<UUID> validatedMenuIds = new LinkedHashSet<>();
        for (UUID menuItemId : menuItemIds) {
            MenuItem item = itemRepository.findAccessibleById(menuItemId)
                    .orElseThrow(DefaultOrderItemAvailabilityValidator::unavailable);
            if (item.getStatus() != MenuItemStatus.ACTIVE
                    || !item.getIkalCompanyId().equals(ikalCompanyId)
                    || !item.getBrandId().equals(command.brandId())) {
                throw unavailable();
            }
            if (validatedMenuIds.add(item.getMenuId())) {
                Menu menu = menuRepository.findAccessibleById(item.getMenuId())
                        .orElseThrow(DefaultOrderItemAvailabilityValidator::unavailable);
                if (menu.getStatus() != MenuStatus.ACTIVE
                        || !menu.getBrandId().equals(command.brandId())) {
                    throw unavailable();
                }
            }
        }
    }

    private static IllegalArgumentException unavailable() {
        return new IllegalArgumentException(UNAVAILABLE_MESSAGE);
    }
}
