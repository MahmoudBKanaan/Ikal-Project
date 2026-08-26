package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.customer.dto.CreateCustomerOrderRequest;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateCustomerOrderCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.order.service.CustomerOrderCreationService;
import com.ikal.ops.order.service.CustomerOrderPricingContextFactory;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class CustomerOrderCreationControllerTest {
    @Mock private CustomerOrderCreationService creationService;
    @Mock private CustomerOrderPricingContextFactory pricingContexts;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new CustomerOrderCreationController(creationService, pricingContexts))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void ignoresClientPricesAndTotalsAndCreatesOrderFromServerPricingContext() throws Exception {
        UUID brand = UUID.randomUUID();
        UUID channel = UUID.randomUUID();
        UUID item = UUID.randomUUID();
        OrderPricingRequest pricing = new OrderPricingRequest(user.ikalCompanyId(),
                new com.ikal.ops.order.dto.CreateOrderCommand(brand, null, channel, null,
                        "app-123", OrderType.PICKUP, null,
                        List.of(new com.ikal.ops.order.dto.CreateOrderItemCommand(
                                item, 1, List.of(), List.of()))),
                user, LocalDate.parse("2026-07-14"), List.of(), null,
                new ServerResolvedTaxRule(BigDecimal.ZERO, false));
        when(pricingContexts.create(any(), org.mockito.ArgumentMatchers.same(user)))
                .thenReturn(pricing);
        Order saved = order(brand, channel);
        when(creationService.createOrder(any(CreateCustomerOrderCommand.class))).thenReturn(saved);

        mockMvc.perform(post("/api/v1/customer/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"brandId":"%s","salesChannelId":"%s","orderType":"PICKUP",
                                 "paymentMethod":"CASH",
                                 "externalOrderId":"app-123",
                                 "subtotal":0,"discountTotal":999,"deliveryFee":999,
                                 "taxTotal":999,"grandTotal":0,"currency":"USD",
                                 "items":[{"menuItemId":"%s","quantity":1,
                                           "unitPrice":0,"totalPrice":0}]}
                                """.formatted(brand, channel, item)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(saved.getId().toString()))
                .andExpect(jsonPath("$.data.grandTotal").value(10.0));
        ArgumentCaptor<CreateCustomerOrderCommand> command =
                ArgumentCaptor.forClass(CreateCustomerOrderCommand.class);
        verify(creationService).createOrder(command.capture());
        assertThat(command.getValue().pricingRequest()).isSameAs(pricing);
    }

    @Test
    void rejectsIncompleteSelectionsBeforeOrderCreation() throws Exception {
        mockMvc.perform(post("/api/v1/customer/orders")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verify(creationService, never()).createOrder(any());
    }

    @Test
    void endpointRequiresAuthenticationAndRequestExcludesAuthoritativeFields() throws Exception {
        PreAuthorize security = CustomerOrderCreationController.class.getDeclaredMethod(
                        "create", CurrentUser.class, CreateCustomerOrderRequest.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(security.value()).isEqualTo("isAuthenticated()");
        assertThat(CreateCustomerOrderRequest.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("customerId", "subtotal", "discountTotal", "deliveryFee",
                        "taxTotal", "grandTotal", "taxRate", "discounts");
    }

    @Test
    void rejectsClientSuppliedLegalEntityId() throws Exception {
        UUID brand = UUID.randomUUID();
        UUID channel = UUID.randomUUID();
        UUID item = UUID.randomUUID();
        assertThatThrownBy(() -> mockMvc.perform(post("/api/v1/customer/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"brandId":"%s","salesChannelId":"%s","orderType":"PICKUP",
                                 "paymentMethod":"CASH","legalEntityId":"%s",
                                 "externalOrderId":"app-123",
                                 "items":[{"menuItemId":"%s","quantity":1}]}
                                """.formatted(brand, channel, UUID.randomUUID(), item))))
                .hasCauseInstanceOf(com.ikal.ops.accounting.domain.InvoiceProblemException.class);
        verify(creationService, never()).createOrder(any());
    }

    private static Order order(UUID brand, UUID channel) throws Exception {
        Order order = new Order(UUID.randomUUID(), null, brand, null, null, UUID.randomUUID(),
                channel, OrderType.PICKUP, new BigDecimal("10.0000"), BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("10.0000"), "SAR", null);
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(order, UUID.randomUUID());
        return order;
    }
}
