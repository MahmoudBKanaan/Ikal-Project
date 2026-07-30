package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultOrderItemAvailabilityValidatorTest {
    @Mock private MenuItemRepository itemRepository;
    @Mock private MenuRepository menuRepository;

    private OrderItemAvailabilityValidator validator;
    private UUID companyId;
    private UUID brandId;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        validator = new DefaultOrderItemAvailabilityValidator(itemRepository, menuRepository);
        lenient().when(menuRepository.findAccessibleById(any()))
                .thenReturn(Optional.of(menu(brandId)));
    }

    @Test
    void acceptsActiveItemsOwnedByOrderCompanyAndBrand() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        when(itemRepository.findAccessibleById(firstId))
                .thenReturn(Optional.of(item(companyId, brandId)));
        when(itemRepository.findAccessibleById(secondId))
                .thenReturn(Optional.of(item(companyId, brandId)));

        assertThatCode(() -> validator.validate(companyId, command(brandId, firstId, secondId)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsInactiveItemAtOrderTime() {
        UUID itemId = UUID.randomUUID();
        MenuItem inactive = item(companyId, brandId);
        inactive.deactivate("Temporarily unavailable");
        when(itemRepository.findAccessibleById(itemId)).thenReturn(Optional.of(inactive));

        assertUnavailable(() -> validator.validate(companyId, command(brandId, itemId)));
    }

    @Test
    void rejectsActiveItemWhenOwningMenuIsInactiveAtOrderTime() {
        UUID itemId = UUID.randomUUID();
        MenuItem activeItem = item(companyId, brandId);
        Menu inactiveMenu = menu(brandId);
        inactiveMenu.deactivate("Ordering is paused");
        when(itemRepository.findAccessibleById(itemId)).thenReturn(Optional.of(activeItem));
        when(menuRepository.findAccessibleById(activeItem.getMenuId()))
                .thenReturn(Optional.of(inactiveMenu));

        assertUnavailable(() -> validator.validate(companyId, command(brandId, itemId)));
    }

    @Test
    void rejectsActiveItemWhenOwningMenuIsMissingOrDeleted() {
        UUID itemId = UUID.randomUUID();
        MenuItem activeItem = item(companyId, brandId);
        when(itemRepository.findAccessibleById(itemId)).thenReturn(Optional.of(activeItem));
        when(menuRepository.findAccessibleById(activeItem.getMenuId())).thenReturn(Optional.empty());

        assertUnavailable(() -> validator.validate(companyId, command(brandId, itemId)));
    }

    @Test
    void rejectsActiveItemWhenOwningMenuBelongsToAnotherBrand() {
        UUID itemId = UUID.randomUUID();
        MenuItem activeItem = item(companyId, brandId);
        when(itemRepository.findAccessibleById(itemId)).thenReturn(Optional.of(activeItem));
        when(menuRepository.findAccessibleById(activeItem.getMenuId()))
                .thenReturn(Optional.of(menu(UUID.randomUUID())));

        assertUnavailable(() -> validator.validate(companyId, command(brandId, itemId)));
    }

    @Test
    void rejectsMissingItemWithSafeUnavailableMessage() {
        UUID itemId = UUID.randomUUID();
        when(itemRepository.findAccessibleById(itemId)).thenReturn(Optional.empty());

        assertUnavailable(() -> validator.validate(companyId, command(brandId, itemId)));
    }

    @Test
    void rejectsCrossBrandAndCrossCompanyItemsWithoutLeakingTheirExistence() {
        UUID crossBrandId = UUID.randomUUID();
        when(itemRepository.findAccessibleById(crossBrandId))
                .thenReturn(Optional.of(item(companyId, UUID.randomUUID())));
        assertUnavailable(() -> validator.validate(companyId, command(brandId, crossBrandId)));

        UUID crossCompanyId = UUID.randomUUID();
        when(itemRepository.findAccessibleById(crossCompanyId))
                .thenReturn(Optional.of(item(UUID.randomUUID(), brandId)));
        assertUnavailable(() -> validator.validate(companyId, command(brandId, crossCompanyId)));
    }

    @Test
    void validatesDuplicateMenuItemOnlyOnce() {
        UUID itemId = UUID.randomUUID();
        when(itemRepository.findAccessibleById(itemId))
                .thenReturn(Optional.of(item(companyId, brandId)));

        validator.validate(companyId, command(brandId, itemId, itemId));

        verify(itemRepository).findAccessibleById(itemId);
    }

    @Test
    void rejectsMissingValidationContext() {
        CreateOrderCommand command = command(brandId, UUID.randomUUID());
        assertThatThrownBy(() -> validator.validate(null, command))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> validator.validate(companyId, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("command is required");
    }

    private static void assertUnavailable(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu item is unavailable");
    }

    private static CreateOrderCommand command(UUID brandId, UUID... menuItemIds) {
        List<CreateOrderItemCommand> items = java.util.Arrays.stream(menuItemIds)
                .map(id -> new CreateOrderItemCommand(id, 1, List.of(), List.of()))
                .toList();
        return new CreateOrderCommand(brandId, UUID.randomUUID(), UUID.randomUUID(),
                null, "ORDER-" + UUID.randomUUID(), OrderType.PICKUP, null, items);
    }

    private static Menu menu(UUID brandId) {
        return new Menu(brandId, "Ordering menu", "قائمة الطلبات");
    }

    private static MenuItem item(UUID companyId, UUID brandId) {
        return new MenuItem(companyId, brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Available item", "صنف متاح", "Description", "الوصف", null, 10, null);
    }
}
