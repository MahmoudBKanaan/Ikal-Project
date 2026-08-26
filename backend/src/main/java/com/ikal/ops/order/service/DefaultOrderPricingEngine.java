package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.menu.domain.PriceStatus;
import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.menu.dto.MenuItemPriceResponse;
import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.dto.ValidatedSpecificationOption;
import com.ikal.ops.menu.service.MenuItemPricingService;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Composes availability, selection, effective-price, and totals rules into one engine. */
@Service
public class DefaultOrderPricingEngine implements OrderPricingEngine {
    private final OrderItemAvailabilityValidator itemAvailabilityValidator;
    private final OrderOutletAvailabilityValidator outletAvailabilityValidator;
    private final OrderModifierSelectionValidator modifierValidator;
    private final OrderItemSpecificationValidator specificationValidator;
    private final MenuItemPricingService menuItemPricingService;
    private final OrderSubtotalCalculator subtotalCalculator;
    private final OrderDiscountTotalCalculator discountCalculator;
    private final OrderDeliveryFeeCalculator deliveryFeeCalculator;
    private final OrderTaxTotalCalculator taxCalculator;
    private final OrderGrandTotalCalculator grandTotalCalculator;
    private final OfferPricingService offerPricingService;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultOrderPricingEngine(
            OrderItemAvailabilityValidator itemAvailabilityValidator,
            OrderOutletAvailabilityValidator outletAvailabilityValidator,
            OrderModifierSelectionValidator modifierValidator,
            OrderItemSpecificationValidator specificationValidator,
            MenuItemPricingService menuItemPricingService,
            OrderSubtotalCalculator subtotalCalculator,
            OrderDiscountTotalCalculator discountCalculator,
            OrderDeliveryFeeCalculator deliveryFeeCalculator,
            OrderTaxTotalCalculator taxCalculator,
            OrderGrandTotalCalculator grandTotalCalculator,
            OfferPricingService offerPricingService) {
        this.itemAvailabilityValidator = Objects.requireNonNull(itemAvailabilityValidator);
        this.outletAvailabilityValidator = Objects.requireNonNull(outletAvailabilityValidator);
        this.modifierValidator = Objects.requireNonNull(modifierValidator);
        this.specificationValidator = Objects.requireNonNull(specificationValidator);
        this.menuItemPricingService = Objects.requireNonNull(menuItemPricingService);
        this.subtotalCalculator = Objects.requireNonNull(subtotalCalculator);
        this.discountCalculator = Objects.requireNonNull(discountCalculator);
        this.deliveryFeeCalculator = Objects.requireNonNull(deliveryFeeCalculator);
        this.taxCalculator = Objects.requireNonNull(taxCalculator);
        this.grandTotalCalculator = Objects.requireNonNull(grandTotalCalculator);
        this.offerPricingService = Objects.requireNonNull(offerPricingService);
    }

    public DefaultOrderPricingEngine(
            OrderItemAvailabilityValidator itemAvailabilityValidator,
            OrderOutletAvailabilityValidator outletAvailabilityValidator,
            OrderModifierSelectionValidator modifierValidator,
            OrderItemSpecificationValidator specificationValidator,
            MenuItemPricingService menuItemPricingService,
            OrderSubtotalCalculator subtotalCalculator,
            OrderDiscountTotalCalculator discountCalculator,
            OrderDeliveryFeeCalculator deliveryFeeCalculator,
            OrderTaxTotalCalculator taxCalculator,
            OrderGrandTotalCalculator grandTotalCalculator) {
        this(itemAvailabilityValidator, outletAvailabilityValidator, modifierValidator,
                specificationValidator, menuItemPricingService, subtotalCalculator,
                discountCalculator, deliveryFeeCalculator, taxCalculator, grandTotalCalculator,
                OfferPricingService.NONE);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderPricingResult price(OrderPricingRequest request) {
        Objects.requireNonNull(request, "request is required");
        if (!request.ikalCompanyId().equals(request.user().ikalCompanyId())
                && !request.user().isCeo()) {
            throw new IllegalArgumentException("pricing company is unavailable");
        }

        itemAvailabilityValidator.validate(request.ikalCompanyId(), request.command());
        outletAvailabilityValidator.validate(request.ikalCompanyId(), request.command());
        List<ModifierValidationResult> modifiers =
                modifierValidator.validate(request.command(), request.user());
        List<ItemSpecificationValidationResult> specifications =
                specificationValidator.validate(request.command(), request.user());

        if (modifiers.size() != request.command().items().size()
                || specifications.size() != request.command().items().size()) {
            throw new IllegalStateException("selection validation result count is inconsistent");
        }

        List<ServerPricedOrderItem> pricedItems = new ArrayList<>();
        String currency = null;
        for (int index = 0; index < request.command().items().size(); index++) {
            CreateOrderItemCommand item = request.command().items().get(index);
            MenuItemPriceResponse price = Objects.requireNonNull(
                    menuItemPricingService.resolveEffectivePrice(
                            item.menuItemId(), request.command().outletId(),
                            request.command().salesChannelId(), request.effectiveDate(), request.user()),
                    "effective menu item price is required");
            if (!isValidEffectivePrice(price, item, request)) {
                throw new IllegalStateException("effective menu item price is inconsistent");
            }
            if (price.taxIncluded()) {
                throw new IllegalArgumentException(
                        "tax-inclusive prices require an approved inclusive-tax policy");
            }
            if (price.currency() == null || price.currency().isBlank()) {
                throw new IllegalStateException("effective menu item currency is required");
            }
            if (currency == null) {
                currency = price.currency();
            } else if (!currency.equalsIgnoreCase(price.currency())) {
                throw new IllegalArgumentException("order item currencies are inconsistent");
            }
            pricedItems.add(new ServerPricedOrderItem(
                    MoneyValues.parse(price.price()),
                    modifiers.get(index).modifiers().stream()
                            .map(ValidatedModifier::priceDelta).toList(),
                    specifications.get(index).options().stream()
                            .map(ValidatedSpecificationOption::priceDelta).toList(),
                    item.quantity()));
        }

        BigDecimal subtotal = subtotalCalculator.calculate(pricedItems);
        List<com.ikal.ops.order.dto.AppliedOffer> appliedOffers =
                offerPricingService.evaluate(request, pricedItems, subtotal);
        List<com.ikal.ops.order.dto.ServerValidatedDiscount> discounts = new ArrayList<>(request.discounts());
        discounts.addAll(appliedOffers.stream()
                .map(value -> new com.ikal.ops.order.dto.ServerValidatedDiscount(value.discountAmount()))
                .toList());
        BigDecimal discountTotal = discountCalculator.calculate(subtotal, discounts);
        BigDecimal deliveryFee = deliveryFeeCalculator.calculate(
                request.command().orderType(), request.deliveryFee());
        BigDecimal taxTotal = taxCalculator.calculate(
                subtotal, discountTotal, deliveryFee, request.taxRule());
        BigDecimal grandTotal = grandTotalCalculator.calculate(
                subtotal, discountTotal, deliveryFee, taxTotal);
        return new OrderPricingResult(pricedItems, modifiers, specifications, subtotal,
                discountTotal, deliveryFee, taxTotal, grandTotal, currency, appliedOffers);
    }

    private static boolean isValidEffectivePrice(
            MenuItemPriceResponse price,
            CreateOrderItemCommand item,
            OrderPricingRequest request) {
        return item.menuItemId().equals(price.menuItemId())
                && price.status() == PriceStatus.ACTIVE
                && isValidPrice(price.price())
                && price.validFrom() != null
                && !request.effectiveDate().isBefore(price.validFrom())
                && (price.validTo() == null || !request.effectiveDate().isAfter(price.validTo()))
                && (price.outletId() == null
                        || price.outletId().equals(request.command().outletId()))
                && (price.salesChannelId() == null
                        || price.salesChannelId().equals(request.command().salesChannelId()));
    }

    private static boolean isValidPrice(String price) {
        try {
            MoneyValues.parse(price);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
