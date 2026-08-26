package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.SpecificationType;
import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.dto.ValidatedSpecificationOption;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.domain.OrderItemSpecificationOption;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.domain.GuestOrderCustomerData;
import com.ikal.ops.order.dto.AppliedOffer;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderItemSpecificationOptionRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.security.CurrentUser;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultOrderCreationServiceTest {
    @Mock private OrderPricingEngine pricingEngine;
    @Mock private OrderKitchenAvailabilityValidator kitchenAvailabilityValidator;
    @Mock private MenuItemRepository menuItemRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private OrderItemModifierRepository modifierRepository;
    @Mock private OrderItemSpecificationOptionRepository specificationOptionRepository;
    @Mock private OrderOfferSnapshotService offerSnapshots;

    private OrderCreationService service;
    private UUID companyId;
    private UUID brandId;
    private UUID outletId;
    private UUID kitchenId;
    private UUID customerId;
    private UUID itemId;
    private UUID modifierId;
    private CurrentUser user;

    @BeforeEach
    void setUp() {
        service = new DefaultOrderCreationService(pricingEngine, kitchenAvailabilityValidator,
                menuItemRepository, orderRepository, orderItemRepository, modifierRepository,
                specificationOptionRepository);
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        outletId = UUID.randomUUID();
        kitchenId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        itemId = UUID.randomUUID();
        modifierId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "order-creator",
                Set.of("menu.read"), Set.of());
    }

    @Test
    void transactionallyCreatesDraftOrderAndTrustedItemModifierSnapshots() throws Exception {
        CreateOrderCommand command = command();
        OrderPricingRequest pricingRequest = pricingRequest(command);
        OrderPricingResult pricing = pricingResult();
        MenuItem menuItem = menuItem(companyId, brandId);
        when(pricingEngine.price(pricingRequest)).thenReturn(pricing);
        when(menuItemRepository.findAccessibleById(itemId)).thenReturn(Optional.of(menuItem));
        when(orderRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Order.class)))
                .thenAnswer(invocation -> withId(
                        invocation.<Order>getArgument(0), UUID.randomUUID()));
        when(orderItemRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(OrderItem.class)))
                .thenAnswer(invocation -> withId(
                        invocation.<OrderItem>getArgument(0), UUID.randomUUID()));

        Order created = service.create(new CreatePricedOrderRequest(
                pricingRequest, null, kitchenId, customerId));

        assertThat(created.getStatus()).isEqualTo(OrderStatus.DRAFT);
        assertThat(created.getBrandId()).isEqualTo(brandId);
        assertThat(created.getOutletId()).isEqualTo(outletId);
        assertThat(created.getKitchenId()).isEqualTo(kitchenId);
        assertThat(created.getCustomerId()).isEqualTo(customerId);
        assertThat(created.getSubtotal()).isEqualByComparingTo("57.0000");
        assertThat(created.getGrandTotal()).isEqualByComparingTo("57.0000");
        assertThat(created.getCreatedBy()).isEqualTo(user.userId());

        ArgumentCaptor<OrderItem> itemCaptor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemRepository).saveAndFlush(itemCaptor.capture());
        OrderItem snapshot = itemCaptor.getValue();
        assertThat(snapshot.getMenuItemId()).isEqualTo(itemId);
        assertThat(snapshot.getProductId()).isEqualTo(menuItem.getProductId());
        assertThat(snapshot.getItemNameSnapshotEn()).isEqualTo("Chicken Kabsa");
        assertThat(snapshot.getItemNameSnapshotAr()).isEqualTo("كبسة دجاج");
        assertThat(snapshot.getQuantity()).isEqualTo(2);
        assertThat(snapshot.getUnitPrice()).isEqualByComparingTo("28.5000");
        assertThat(snapshot.getTotalPrice()).isEqualByComparingTo("57.0000");
        assertThat(snapshot.getCreatedBy()).isEqualTo(user.userId());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<OrderItemModifier>> modifiersCaptor =
                ArgumentCaptor.forClass(List.class);
        verify(modifierRepository).saveAll(modifiersCaptor.capture());
        assertThat(modifiersCaptor.getValue()).singleElement().satisfies(modifier -> {
            assertThat(modifier.getModifierId()).isEqualTo(modifierId);
            assertThat(modifier.getModifierNameSnapshotEn()).isEqualTo("Extra meat");
            assertThat(modifier.getModifierNameSnapshotAr()).isEqualTo("لحم إضافي");
            assertThat(modifier.getPriceDeltaSnapshot()).isEqualByComparingTo("2.5000");
            assertThat(modifier.getCreatedBy()).isEqualTo(user.userId());
        });

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<OrderItemSpecificationOption>> specificationsCaptor =
                ArgumentCaptor.forClass(List.class);
        verify(specificationOptionRepository).saveAll(specificationsCaptor.capture());
        assertThat(specificationsCaptor.getValue()).singleElement().satisfies(option -> {
            assertThat(option.getSpecificationNameSnapshotEn()).isEqualTo("Size");
            assertThat(option.getSpecificationNameSnapshotAr()).isEqualTo("الحجم");
            assertThat(option.getOptionNameSnapshotEn()).isEqualTo("Large");
            assertThat(option.getOptionNameSnapshotAr()).isEqualTo("كبير");
            assertThat(option.getPriceDeltaSnapshot()).isEqualByComparingTo("1.0000");
            assertThat(option.getCreatedBy()).isEqualTo(user.userId());
        });
        verify(kitchenAvailabilityValidator).validate(
                companyId, brandId, outletId, kitchenId);
        verify(pricingEngine).price(pricingRequest);
    }

    @Test
    void persistsBackendEvaluatedOfferSnapshotsWithTheCreatedOrder() throws Exception {
        CreateOrderCommand command = command();
        OrderPricingRequest pricingRequest = pricingRequest(command);
        AppliedOffer applied = new AppliedOffer(UUID.randomUUID(), "WRAP_21", "Wrap offer",
                "عرض الراب", "FIXED_ITEM_PRICE", money("21.0000"), money("8.0000"), 1, false,
                "Applied Wrap offer for a 8.0000 discount",
                "تم تطبيق عرض الراب بخصم 8.0000", null, null);
        OrderPricingResult pricing = new OrderPricingResult(
                pricingResult().pricedItems(), pricingResult().modifierSelections(),
                pricingResult().specificationSelections(), money("57.0000"), money("8.0000"),
                money("0.0000"), money("0.0000"), money("49.0000"), "SAR", List.of(applied));
        when(pricingEngine.price(pricingRequest)).thenReturn(pricing);
        when(menuItemRepository.findAccessibleById(itemId))
                .thenReturn(Optional.of(menuItem(companyId, brandId)));
        when(orderRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Order.class)))
                .thenAnswer(invocation -> withId(invocation.getArgument(0), UUID.randomUUID()));
        when(orderItemRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(OrderItem.class)))
                .thenAnswer(invocation -> withId(invocation.getArgument(0), UUID.randomUUID()));
        OrderCreationService offerService = new DefaultOrderCreationService(pricingEngine,
                kitchenAvailabilityValidator, menuItemRepository, orderRepository,
                orderItemRepository, modifierRepository, specificationOptionRepository,
                offerSnapshots);

        Order created = offerService.create(new CreatePricedOrderRequest(
                pricingRequest, null, kitchenId, customerId));

        assertThat(created.getDiscountTotal()).isEqualByComparingTo("8.0000");
        verify(offerSnapshots).persist(created, customerId, List.of(applied));
    }

    @Test
    void rejectsMissingOrCrossScopeSnapshotSourceWithSafeMessage() throws Exception {
        CreateOrderCommand command = command();
        OrderPricingRequest pricingRequest = pricingRequest(command);
        when(pricingEngine.price(pricingRequest)).thenReturn(pricingResult());
        when(orderRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Order.class)))
                .thenAnswer(invocation -> withId(
                        invocation.<Order>getArgument(0), UUID.randomUUID()));
        when(menuItemRepository.findAccessibleById(itemId))
                .thenReturn(Optional.of(menuItem(UUID.randomUUID(), brandId)));

        assertThatThrownBy(() -> service.create(new CreatePricedOrderRequest(
                pricingRequest, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu item is unavailable");
        verify(orderItemRepository, never()).saveAndFlush(
                org.mockito.ArgumentMatchers.any(OrderItem.class));
        verify(modifierRepository, never()).saveAll(org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void persistsMinimizedGuestContactWithoutCustomerAccountLink() throws Exception {
        CreateOrderCommand command = command();
        OrderPricingRequest pricingRequest = pricingRequest(command);
        when(pricingEngine.price(pricingRequest)).thenReturn(pricingResult());
        when(menuItemRepository.findAccessibleById(itemId))
                .thenReturn(Optional.of(menuItem(companyId, brandId)));
        when(orderRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Order.class)))
                .thenAnswer(invocation -> withId(
                        invocation.<Order>getArgument(0), UUID.randomUUID()));
        when(orderItemRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(OrderItem.class)))
                .thenAnswer(invocation -> withId(
                        invocation.<OrderItem>getArgument(0), UUID.randomUUID()));
        GuestOrderCustomerData guest = new GuestOrderCustomerData(
                "Guest Customer", "+966500000001", "GUEST@EXAMPLE.COM");

        Order created = service.create(new CreatePricedOrderRequest(
                pricingRequest, null, null, null, guest));

        assertThat(created.getCustomerId()).isNull();
        assertThat(created.isGuestOrder()).isTrue();
        assertThat(created.getGuestFullName()).isEqualTo("Guest Customer");
        assertThat(created.getGuestPhone()).isEqualTo("+966500000001");
        assertThat(created.getGuestEmail()).isEqualTo("guest@example.com");
    }

    @Test
    void failsWhenPersistenceDoesNotReturnGeneratedOrderId() {
        CreateOrderCommand command = command();
        OrderPricingRequest pricingRequest = pricingRequest(command);
        when(pricingEngine.price(pricingRequest)).thenReturn(pricingResult());
        when(orderRepository.saveAndFlush(org.mockito.ArgumentMatchers.any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThatThrownBy(() -> service.create(new CreatePricedOrderRequest(
                pricingRequest, null, null, null)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("saved order id is required");
    }

    private CreateOrderCommand command() {
        return new CreateOrderCommand(brandId, outletId, UUID.randomUUID(), null,
                "ORDER-" + UUID.randomUUID(), OrderType.PICKUP, "No onions",
                List.of(new CreateOrderItemCommand(
                        itemId, 2, List.of(modifierId), List.of(UUID.randomUUID()))));
    }

    private OrderPricingRequest pricingRequest(CreateOrderCommand command) {
        return new OrderPricingRequest(companyId, command, user, LocalDate.of(2026, 7, 14),
                List.of(), null, new ServerResolvedTaxRule(BigDecimal.ZERO, false));
    }

    private OrderPricingResult pricingResult() {
        ValidatedModifier modifier = new ValidatedModifier(modifierId, UUID.randomUUID(),
                "Extra meat", "لحم إضافي", money("2.5000"));
        ValidatedSpecificationOption option = new ValidatedSpecificationOption(
                UUID.randomUUID(), SpecificationType.SIZE, "Size", "الحجم", UUID.randomUUID(),
                "Large", "كبير", money("1.0000"));
        return new OrderPricingResult(
                List.of(new ServerPricedOrderItem(money("25.0000"),
                        List.of(money("2.5000")), List.of(money("1.0000")), 2)),
                List.of(new ModifierValidationResult(List.of(modifier), money("2.5000"))),
                List.of(new ItemSpecificationValidationResult(List.of(option), money("1.0000"))),
                money("57.0000"), money("0.0000"), money("0.0000"), money("0.0000"),
                money("57.0000"), "SAR");
    }

    private static MenuItem menuItem(UUID companyId, UUID brandId) throws Exception {
        MenuItem item = new MenuItem(companyId, brandId, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), "Chicken Kabsa", "كبسة دجاج", "Meal", "وجبة",
                null, 20, null);
        return withId(item, UUID.randomUUID());
    }

    private static <T extends BaseEntity> T withId(T entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
        return entity;
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
