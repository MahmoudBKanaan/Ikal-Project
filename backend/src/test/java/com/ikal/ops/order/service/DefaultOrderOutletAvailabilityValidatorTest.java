package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.menu.domain.BranchAvailability;
import com.ikal.ops.menu.repository.BranchAvailabilityRepository;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.repository.OutletRepository;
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
class DefaultOrderOutletAvailabilityValidatorTest {
    @Mock private OutletRepository outletRepository;
    @Mock private BranchAvailabilityRepository availabilityRepository;

    private OrderOutletAvailabilityValidator validator;
    private UUID companyId;
    private UUID brandId;
    private UUID outletId;

    @BeforeEach
    void setUp() {
        validator = new DefaultOrderOutletAvailabilityValidator(
                outletRepository, availabilityRepository);
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        outletId = UUID.randomUUID();
    }

    @Test
    void acceptsExplicitlyAvailableItemsAtActiveScopedOutlet() {
        UUID itemId = UUID.randomUUID();
        when(outletRepository.findAccessibleById(outletId))
                .thenReturn(Optional.of(outlet(companyId, brandId)));
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(itemId, outletId))
                .thenReturn(Optional.of(new BranchAvailability(
                        itemId, outletId, UUID.randomUUID(), true, null, null)));

        assertThatCode(() -> validator.validate(
                companyId, command(brandId, outletId, itemId)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsInactiveMissingAndCrossScopeOutletsWithSafeMessage() {
        Outlet inactive = outlet(companyId, brandId);
        inactive.deactivate("Closed");
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(inactive));
        assertOutletUnavailable(() -> validator.validate(
                companyId, command(brandId, outletId, UUID.randomUUID())));

        UUID missingOutletId = UUID.randomUUID();
        when(outletRepository.findAccessibleById(missingOutletId)).thenReturn(Optional.empty());
        assertOutletUnavailable(() -> validator.validate(
                companyId, command(brandId, missingOutletId, UUID.randomUUID())));

        UUID crossBrandOutletId = UUID.randomUUID();
        when(outletRepository.findAccessibleById(crossBrandOutletId))
                .thenReturn(Optional.of(outlet(companyId, UUID.randomUUID())));
        assertOutletUnavailable(() -> validator.validate(
                companyId, command(brandId, crossBrandOutletId, UUID.randomUUID())));

        UUID crossCompanyOutletId = UUID.randomUUID();
        when(outletRepository.findAccessibleById(crossCompanyOutletId))
                .thenReturn(Optional.of(outlet(UUID.randomUUID(), brandId)));
        assertOutletUnavailable(() -> validator.validate(
                companyId, command(brandId, crossCompanyOutletId, UUID.randomUUID())));
    }

    @Test
    void rejectsMissingOrUnavailableBranchAvailability() {
        UUID missingItemId = UUID.randomUUID();
        when(outletRepository.findAccessibleById(outletId))
                .thenReturn(Optional.of(outlet(companyId, brandId)));
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                missingItemId, outletId)).thenReturn(Optional.empty());
        assertItemUnavailable(() -> validator.validate(
                companyId, command(brandId, outletId, missingItemId)));

        UUID unavailableItemId = UUID.randomUUID();
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(
                unavailableItemId, outletId)).thenReturn(Optional.of(new BranchAvailability(
                        unavailableItemId, outletId, null, false, "Sold out", "نفدت الكمية")));
        assertItemUnavailable(() -> validator.validate(
                companyId, command(brandId, outletId, unavailableItemId)));
    }

    @Test
    void skipsOutletSpecificValidationWhenOrderHasNoOutlet() {
        validator.validate(companyId, command(brandId, null, UUID.randomUUID()));

        verifyNoInteractions(outletRepository, availabilityRepository);
    }

    @Test
    void validatesActiveScopedOutletForExistingOrderRouting() {
        when(outletRepository.findAccessibleById(outletId))
                .thenReturn(Optional.of(outlet(companyId, brandId)));

        assertThatCode(() -> validator.validateRouting(companyId, brandId, outletId))
                .doesNotThrowAnyException();

        verifyNoInteractions(availabilityRepository);
    }

    @Test
    void rejectsInactiveMissingAndCrossScopeOutletForExistingOrderRouting() {
        Outlet inactive = outlet(companyId, brandId);
        inactive.deactivate("Closed");
        when(outletRepository.findAccessibleById(outletId)).thenReturn(Optional.of(inactive));
        assertOutletUnavailable(() -> validator.validateRouting(companyId, brandId, outletId));

        UUID missingId = UUID.randomUUID();
        when(outletRepository.findAccessibleById(missingId)).thenReturn(Optional.empty());
        assertOutletUnavailable(() -> validator.validateRouting(companyId, brandId, missingId));

        UUID crossScopeId = UUID.randomUUID();
        when(outletRepository.findAccessibleById(crossScopeId))
                .thenReturn(Optional.of(outlet(UUID.randomUUID(), UUID.randomUUID())));
        assertOutletUnavailable(() -> validator.validateRouting(
                companyId, brandId, crossScopeId));

        verifyNoInteractions(availabilityRepository);
    }

    @Test
    void skipsExistingOrderOutletRoutingValidationWhenOutletIsOptional() {
        validator.validateRouting(companyId, brandId, null);

        verifyNoInteractions(outletRepository, availabilityRepository);
    }

    @Test
    void validatesDuplicateItemAtOutletOnlyOnce() {
        UUID itemId = UUID.randomUUID();
        when(outletRepository.findAccessibleById(outletId))
                .thenReturn(Optional.of(outlet(companyId, brandId)));
        when(availabilityRepository.findAccessibleByMenuItemIdAndOutletId(itemId, outletId))
                .thenReturn(Optional.of(new BranchAvailability(
                        itemId, outletId, UUID.randomUUID(), true, null, null)));

        validator.validate(companyId, command(brandId, outletId, itemId, itemId));

        verify(availabilityRepository).findAccessibleByMenuItemIdAndOutletId(itemId, outletId);
    }

    @Test
    void rejectsMissingValidationContext() {
        CreateOrderCommand command = command(brandId, outletId, UUID.randomUUID());
        assertThatThrownBy(() -> validator.validate(null, command))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> validator.validate(companyId, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("command is required");
    }

    private static void assertOutletUnavailable(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Outlet is unavailable");
    }

    private static void assertItemUnavailable(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu item is unavailable at outlet");
    }

    private static CreateOrderCommand command(
            UUID brandId, UUID outletId, UUID... menuItemIds) {
        List<CreateOrderItemCommand> items = java.util.Arrays.stream(menuItemIds)
                .map(id -> new CreateOrderItemCommand(id, 1, List.of(), List.of()))
                .toList();
        return new CreateOrderCommand(brandId, outletId, UUID.randomUUID(), null,
                "ORDER-" + UUID.randomUUID(), OrderType.PICKUP, null, items);
    }

    private static Outlet outlet(UUID companyId, UUID brandId) {
        return new Outlet(companyId, brandId, "Outlet", "الفرع", OutletType.PHYSICAL_BRANCH);
    }
}
