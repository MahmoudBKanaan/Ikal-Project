package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.menu.domain.PriceStatus;
import com.ikal.ops.menu.domain.SpecificationType;
import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.menu.dto.MenuItemPriceResponse;
import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.dto.ValidatedSpecificationOption;
import com.ikal.ops.menu.service.MenuItemPricingService;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.AppliedOffer;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.dto.ServerResolvedDeliveryFee;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.order.dto.ServerValidatedDiscount;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultOrderPricingEngineTest {
    @Mock private OrderItemAvailabilityValidator itemAvailabilityValidator;
    @Mock private OrderOutletAvailabilityValidator outletAvailabilityValidator;
    @Mock private OrderModifierSelectionValidator modifierValidator;
    @Mock private OrderItemSpecificationValidator specificationValidator;
    @Mock private MenuItemPricingService menuItemPricingService;

    private OrderPricingEngine engine;
    private UUID companyId;
    private CurrentUser user;

    @BeforeEach
    void setUp() {
        engine = new DefaultOrderPricingEngine(
                itemAvailabilityValidator,
                outletAvailabilityValidator,
                modifierValidator,
                specificationValidator,
                menuItemPricingService,
                new DefaultOrderSubtotalCalculator(),
                new DefaultOrderDiscountTotalCalculator(),
                new DefaultOrderDeliveryFeeCalculator(),
                new DefaultOrderTaxTotalCalculator(),
                new DefaultOrderGrandTotalCalculator());
        companyId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "order-pricing",
                Set.of("menu.read"), Set.of());
    }

    @Test
    void validatesResolvesAndCalculatesCompleteAuthoritativeOrderPricing() {
        UUID itemId = UUID.randomUUID();
        UUID modifierId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.DELIVERY,
                new CreateOrderItemCommand(itemId, 2,
                        List.of(modifierId), List.of(optionId)));
        ModifierValidationResult modifiers = new ModifierValidationResult(List.of(
                new ValidatedModifier(modifierId, UUID.randomUUID(), "Extra", "إضافة",
                        money("2.5000"))), money("2.5000"));
        ItemSpecificationValidationResult specifications =
                new ItemSpecificationValidationResult(List.of(
                        new ValidatedSpecificationOption(UUID.randomUUID(),
                                SpecificationType.SIZE, "Size", "الحجم", optionId,
                                "Large", "كبير", money("1.0000"))), money("1.0000"));
        when(modifierValidator.validate(command, user)).thenReturn(List.of(modifiers));
        when(specificationValidator.validate(command, user)).thenReturn(List.of(specifications));
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(price(itemId, command, "25.0000", "SAR", false));

        OrderPricingResult result = engine.price(new OrderPricingRequest(
                companyId, command, user, LocalDate.of(2026, 7, 14),
                List.of(new ServerValidatedDiscount(money("7.0000"))),
                new ServerResolvedDeliveryFee(money("12.0000")),
                new ServerResolvedTaxRule(new BigDecimal("0.150000"), true)));

        assertThat(result.subtotal()).isEqualByComparingTo("57.0000");
        assertThat(result.discountTotal()).isEqualByComparingTo("7.0000");
        assertThat(result.deliveryFee()).isEqualByComparingTo("12.0000");
        assertThat(result.taxTotal()).isEqualByComparingTo("9.3000");
        assertThat(result.grandTotal()).isEqualByComparingTo("71.3000");
        assertThat(result.currency()).isEqualTo("SAR");
        assertThat(result.pricedItems()).singleElement().satisfies(item -> {
            assertThat(item.baseUnitPrice()).isEqualByComparingTo("25.0000");
            assertThat(item.modifierPriceDeltas()).containsExactly(money("2.5000"));
            assertThat(item.specificationPriceDeltas()).containsExactly(money("1.0000"));
            assertThat(item.quantity()).isEqualTo(2);
        });
        verify(itemAvailabilityValidator).validate(companyId, command);
        verify(outletAvailabilityValidator).validate(companyId, command);
    }

    @Test
    void fullyDiscountedDeliveryTaxesOnlyBackendTaxableDeliveryFee() {
        UUID itemId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.DELIVERY,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(price(itemId, command, "20.0000", "SAR", false));

        OrderPricingResult result = engine.price(new OrderPricingRequest(
                companyId, command, user, LocalDate.of(2026, 7, 14),
                List.of(new ServerValidatedDiscount(money("20.0000"))),
                new ServerResolvedDeliveryFee(money("10.0000")),
                new ServerResolvedTaxRule(new BigDecimal("0.150000"), true)));

        assertThat(result.subtotal()).isEqualByComparingTo("20.0000");
        assertThat(result.discountTotal()).isEqualByComparingTo("20.0000");
        assertThat(result.deliveryFee()).isEqualByComparingTo("10.0000");
        assertThat(result.taxTotal()).isEqualByComparingTo("1.5000");
        assertThat(result.grandTotal()).isEqualByComparingTo("11.5000");
    }

    @Test
    void includesBackendEvaluatedOfferInTotalsAndTraceablePricingResult() {
        UUID itemId = UUID.randomUUID();
        UUID offerId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(price(itemId, command, "100.0000", "SAR", false));
        OfferPricingService offers = (request, items, subtotal) -> List.of(new AppliedOffer(
                offerId, "WELCOME_10", "Welcome offer", "عرض الترحيب", "PERCENTAGE",
                money("10.0000"), money("10.0000"), 10, false,
                "Applied Welcome offer for a 10.0000 discount",
                "تم تطبيق عرض الترحيب بخصم 10.0000", 1, 100));
        OrderPricingEngine offerEngine = new DefaultOrderPricingEngine(
                itemAvailabilityValidator, outletAvailabilityValidator, modifierValidator,
                specificationValidator, menuItemPricingService,
                new DefaultOrderSubtotalCalculator(), new DefaultOrderDiscountTotalCalculator(),
                new DefaultOrderDeliveryFeeCalculator(), new DefaultOrderTaxTotalCalculator(),
                new DefaultOrderGrandTotalCalculator(), offers);

        OrderPricingResult result = offerEngine.price(new OrderPricingRequest(
                companyId, command, user, LocalDate.of(2026, 7, 14), List.of(), null,
                new ServerResolvedTaxRule(BigDecimal.ZERO, false), "WELCOME_10"));

        assertThat(result.discountTotal()).isEqualByComparingTo("10.0000");
        assertThat(result.grandTotal()).isEqualByComparingTo("90.0000");
        assertThat(result.appliedOffers()).singleElement().satisfies(offer -> {
            assertThat(offer.offerId()).isEqualTo(offerId);
            assertThat(offer.code()).isEqualTo("WELCOME_10");
            assertThat(offer.discountAmount()).isEqualByComparingTo("10.0000");
        });
    }

    @Test
    void rejectsInconsistentSelectionResultCountsBeforeReadingAnyPrices() {
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(UUID.randomUUID(), 1, List.of(), List.of()),
                new CreateOrderItemCommand(UUID.randomUUID(), 1, List.of(), List.of()));
        when(modifierValidator.validate(command, user)).thenReturn(List.of(
                new ModifierValidationResult(List.of(), BigDecimal.ZERO)));
        when(specificationValidator.validate(command, user)).thenReturn(List.of(
                new ItemSpecificationValidationResult(List.of(), BigDecimal.ZERO),
                new ItemSpecificationValidationResult(List.of(), BigDecimal.ZERO)));

        assertThatThrownBy(() -> engine.price(request(command)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("selection validation result count is inconsistent");

        verifyNoInteractions(menuItemPricingService);
    }

    @Test
    void rejectsTaxInclusiveEffectivePriceUntilApprovedPolicyExists() {
        UUID itemId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(price(itemId, command, "100.0000", "SAR", true));

        assertThatThrownBy(() -> engine.price(request(command)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("tax-inclusive prices require an approved inclusive-tax policy");
    }

    @Test
    void rejectsMixedCurrenciesAndInconsistentSelectionResults() {
        UUID firstItem = UUID.randomUUID();
        UUID secondItem = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(firstItem, 1, List.of(), List.of()),
                new CreateOrderItemCommand(secondItem, 1, List.of(), List.of()));
        ModifierValidationResult noModifiers =
                new ModifierValidationResult(List.of(), BigDecimal.ZERO);
        ItemSpecificationValidationResult noSpecifications =
                new ItemSpecificationValidationResult(List.of(), BigDecimal.ZERO);
        when(modifierValidator.validate(command, user))
                .thenReturn(List.of(noModifiers, noModifiers));
        when(specificationValidator.validate(command, user))
                .thenReturn(List.of(noSpecifications, noSpecifications));
        when(menuItemPricingService.resolveEffectivePrice(firstItem, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(price(firstItem, command, "10.0000", "SAR", false));
        when(menuItemPricingService.resolveEffectivePrice(secondItem, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(price(secondItem, command, "10.0000", "USD", false));

        assertThatThrownBy(() -> engine.price(request(command)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("order item currencies are inconsistent");
    }

    @Test
    void rejectsInactiveEffectivePriceBeforeOrderTotalsAreCalculated() {
        UUID itemId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(new MenuItemPriceResponse(
                        UUID.randomUUID(), itemId, command.outletId(), command.salesChannelId(),
                        money("25.0000"), "SAR", false,
                        LocalDate.of(2026, 1, 1), null, PriceStatus.INACTIVE));

        assertThatThrownBy(() -> engine.price(request(command)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("effective menu item price is inconsistent");
    }

    @Test
    void rejectsPriceOutsideItsEffectiveDateRange() {
        UUID itemId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(new MenuItemPriceResponse(
                        UUID.randomUUID(), itemId, command.outletId(), command.salesChannelId(),
                        money("25.0000"), "SAR", false,
                        LocalDate.of(2026, 7, 15), null, PriceStatus.ACTIVE));

        assertThatThrownBy(() -> engine.price(request(command)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("effective menu item price is inconsistent");
    }

    @Test
    void rejectsExpiredEffectivePrice() {
        UUID itemId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(new MenuItemPriceResponse(
                        UUID.randomUUID(), itemId, command.outletId(), command.salesChannelId(),
                        money("25.0000"), "SAR", false,
                        LocalDate.of(2026, 1, 1), LocalDate.of(2026, 7, 13), PriceStatus.ACTIVE));

        assertThatThrownBy(() -> engine.price(request(command)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("effective menu item price is inconsistent");
    }

    @Test
    void rejectsNegativeEffectivePrice() {
        UUID itemId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(new MenuItemPriceResponse(
                        UUID.randomUUID(), itemId, command.outletId(), command.salesChannelId(),
                        money("-1.0000"), "SAR", false,
                        LocalDate.of(2026, 1, 1), null, PriceStatus.ACTIVE));

        assertThatThrownBy(() -> engine.price(request(command)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("effective menu item price is inconsistent");
    }

    @Test
    void rejectsPriceForDifferentOutletOrSalesChannel() {
        UUID itemId = UUID.randomUUID();
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), LocalDate.of(2026, 7, 14), user))
                .thenReturn(new MenuItemPriceResponse(
                        UUID.randomUUID(), itemId, UUID.randomUUID(), UUID.randomUUID(),
                        money("25.0000"), "SAR", false,
                        LocalDate.of(2026, 1, 1), null, PriceStatus.ACTIVE));

        assertThatThrownBy(() -> engine.price(request(command)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("effective menu item price is inconsistent");
    }

    @Test
    void acceptsPriceOnInclusiveValidityBoundaries() {
        UUID itemId = UUID.randomUUID();
        LocalDate effectiveDate = LocalDate.of(2026, 7, 14);
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(itemId, 1, List.of(), List.of()));
        stubEmptySelections(command);
        when(menuItemPricingService.resolveEffectivePrice(itemId, command.outletId(),
                command.salesChannelId(), effectiveDate, user))
                .thenReturn(new MenuItemPriceResponse(
                        UUID.randomUUID(), itemId, null, null,
                        money("25.0000"), "SAR", false,
                        effectiveDate, effectiveDate, PriceStatus.ACTIVE));

        OrderPricingResult result = engine.price(request(command));

        assertThat(result.subtotal()).isEqualByComparingTo("25.0000");
        assertThat(result.grandTotal()).isEqualByComparingTo("25.0000");
    }

    @Test
    void rejectsCrossCompanyPricingContextBeforeReadingPrices() {
        CreateOrderCommand command = command(OrderType.PICKUP,
                new CreateOrderItemCommand(UUID.randomUUID(), 1, List.of(), List.of()));
        OrderPricingRequest request = new OrderPricingRequest(UUID.randomUUID(), command, user,
                LocalDate.of(2026, 7, 14), List.of(), null,
                new ServerResolvedTaxRule(BigDecimal.ZERO, false));

        assertThatThrownBy(() -> engine.price(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("pricing company is unavailable");
    }

    private void stubEmptySelections(CreateOrderCommand command) {
        when(modifierValidator.validate(command, user)).thenReturn(List.of(
                new ModifierValidationResult(List.of(), BigDecimal.ZERO)));
        when(specificationValidator.validate(command, user)).thenReturn(List.of(
                new ItemSpecificationValidationResult(List.of(), BigDecimal.ZERO)));
    }

    private OrderPricingRequest request(CreateOrderCommand command) {
        return new OrderPricingRequest(companyId, command, user, LocalDate.of(2026, 7, 14),
                List.of(), null, new ServerResolvedTaxRule(BigDecimal.ZERO, false));
    }

    private static CreateOrderCommand command(
            OrderType orderType, CreateOrderItemCommand... items) {
        return new CreateOrderCommand(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                null, "ORDER-" + UUID.randomUUID(), orderType, null, List.of(items));
    }

    private static MenuItemPriceResponse price(UUID itemId, CreateOrderCommand command,
            String amount, String currency, boolean taxIncluded) {
        return new MenuItemPriceResponse(UUID.randomUUID(), itemId, command.outletId(),
                command.salesChannelId(), money(amount), currency, taxIncluded,
                LocalDate.of(2026, 1, 1), null, PriceStatus.ACTIVE);
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
