package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.kitchen.repository.BrandKitchenRepository;
import com.ikal.ops.kitchen.repository.KitchenRepository;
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
class DefaultOrderKitchenAvailabilityValidatorTest {
    @Mock private KitchenRepository kitchenRepository;
    @Mock private BrandKitchenRepository brandKitchenRepository;

    private OrderKitchenAvailabilityValidator validator;
    private UUID companyId;
    private UUID brandId;
    private UUID outletId;
    private UUID kitchenId;

    @BeforeEach
    void setUp() {
        validator = new DefaultOrderKitchenAvailabilityValidator(
                kitchenRepository, brandKitchenRepository);
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        outletId = UUID.randomUUID();
        kitchenId = UUID.randomUUID();
    }

    @Test
    void acceptsActiveKitchenWithActiveBrandRoutingAtSelectedOutlet() {
        when(kitchenRepository.findAccessibleById(kitchenId))
                .thenReturn(Optional.of(kitchen(companyId, outletId)));
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, kitchenId))
                .thenReturn(Optional.of(new BrandKitchen(brandId, kitchenId)));

        assertThatCode(() -> validator.validate(companyId, brandId, outletId, kitchenId))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsActiveBrandKitchenForOrderWithoutSelectedOutlet() {
        when(kitchenRepository.findAccessibleById(kitchenId))
                .thenReturn(Optional.of(kitchen(companyId, outletId)));
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, kitchenId))
                .thenReturn(Optional.of(new BrandKitchen(brandId, kitchenId)));

        assertThatCode(() -> validator.validate(companyId, brandId, null, kitchenId))
                .doesNotThrowAnyException();
    }

    @Test
    void skipsKitchenValidationWhileOrderIsUnassigned() {
        validator.validate(companyId, brandId, outletId, null);

        verifyNoInteractions(kitchenRepository, brandKitchenRepository);
    }

    @Test
    void rejectsMissingInactiveCrossCompanyAndWrongOutletKitchenSafely() {
        when(kitchenRepository.findAccessibleById(kitchenId)).thenReturn(Optional.empty());
        assertUnavailable(() -> validator.validate(companyId, brandId, outletId, kitchenId));

        UUID inactiveId = UUID.randomUUID();
        Kitchen inactive = kitchen(companyId, outletId);
        inactive.deactivate("Closed");
        when(kitchenRepository.findAccessibleById(inactiveId)).thenReturn(Optional.of(inactive));
        assertUnavailable(() -> validator.validate(companyId, brandId, outletId, inactiveId));

        UUID crossCompanyId = UUID.randomUUID();
        when(kitchenRepository.findAccessibleById(crossCompanyId))
                .thenReturn(Optional.of(kitchen(UUID.randomUUID(), outletId)));
        assertUnavailable(() -> validator.validate(
                companyId, brandId, outletId, crossCompanyId));

        UUID wrongOutletId = UUID.randomUUID();
        when(kitchenRepository.findAccessibleById(wrongOutletId))
                .thenReturn(Optional.of(kitchen(companyId, UUID.randomUUID())));
        assertUnavailable(() -> validator.validate(
                companyId, brandId, outletId, wrongOutletId));
    }

    @Test
    void rejectsMissingOrInactiveBrandKitchenRouting() {
        when(kitchenRepository.findAccessibleById(kitchenId))
                .thenReturn(Optional.of(kitchen(companyId, outletId)));
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, kitchenId))
                .thenReturn(Optional.empty());
        assertUnavailable(() -> validator.validate(companyId, brandId, outletId, kitchenId));

        UUID inactiveRoutingKitchenId = UUID.randomUUID();
        when(kitchenRepository.findAccessibleById(inactiveRoutingKitchenId))
                .thenReturn(Optional.of(kitchen(companyId, outletId)));
        BrandKitchen inactiveRouting = new BrandKitchen(brandId, inactiveRoutingKitchenId);
        inactiveRouting.deactivate("Routing disabled");
        when(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(
                brandId, inactiveRoutingKitchenId)).thenReturn(Optional.of(inactiveRouting));
        assertUnavailable(() -> validator.validate(
                companyId, brandId, outletId, inactiveRoutingKitchenId));
    }

    @Test
    void rejectsMissingRequiredScopeContext() {
        assertThatThrownBy(() -> validator.validate(null, brandId, outletId, kitchenId))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> validator.validate(companyId, null, outletId, kitchenId))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandId is required");
    }

    private static void assertUnavailable(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Kitchen is unavailable");
    }

    private static Kitchen kitchen(UUID companyId, UUID outletId) {
        return new Kitchen(companyId, outletId, "Main kitchen", "المطبخ الرئيسي",
                KitchenType.BRAND_KITCHEN);
    }
}
