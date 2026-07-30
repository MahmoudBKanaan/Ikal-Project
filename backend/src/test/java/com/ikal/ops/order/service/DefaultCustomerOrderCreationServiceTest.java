package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateCustomerOrderCommand;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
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
class DefaultCustomerOrderCreationServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private OrderCreationService orderCreationService;
    @Mock private Order createdOrder;

    private CustomerOrderCreationService service;
    private UUID companyId;
    private CurrentUser user;
    private OrderPricingRequest pricingRequest;

    @BeforeEach
    void setUp() {
        service = new DefaultCustomerOrderCreationService(
                customerRepository, orderCreationService);
        companyId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "customer-order",
                Set.of("menu.read"), Set.of());
        pricingRequest = pricingRequest(user);
    }

    @Test
    void resolvesActiveCustomerFromAuthenticatedIdentityAndCreatesAccountOrder()
            throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        Customer customer = activeCustomer(companyId, user.userId(), customerId);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(orderCreationService.create(org.mockito.ArgumentMatchers.any()))
                .thenReturn(createdOrder);

        Order result = service.createOrder(new CreateCustomerOrderCommand(
                pricingRequest, legalEntityId, kitchenId));

        assertThat(result).isSameAs(createdOrder);
        ArgumentCaptor<CreatePricedOrderRequest> captor =
                ArgumentCaptor.forClass(CreatePricedOrderRequest.class);
        verify(orderCreationService).create(captor.capture());
        assertThat(captor.getValue().customerId()).isEqualTo(customerId);
        assertThat(captor.getValue().guestCustomerData()).isNull();
        assertThat(captor.getValue().legalEntityId()).isEqualTo(legalEntityId);
        assertThat(captor.getValue().kitchenId()).isEqualTo(kitchenId);
        assertThat(captor.getValue().pricingRequest()).isSameAs(pricingRequest);
    }

    @Test
    void rejectsMissingAndCrossCompanyCustomerWithoutExposingProfile() throws Exception {
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.empty());
        assertUnavailable();

        Customer crossCompany = activeCustomer(
                UUID.randomUUID(), user.userId(), UUID.randomUUID());
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(crossCompany));
        assertUnavailable();

        verify(orderCreationService, never()).create(
                org.mockito.ArgumentMatchers.any(CreatePricedOrderRequest.class));
    }

    @Test
    void rejectsPendingInactiveAndBlockedCustomers() throws Exception {
        Customer pending = customer(companyId, user.userId(), UUID.randomUUID());
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(pending));
        assertInactive();

        Customer inactive = activeCustomer(companyId, user.userId(), UUID.randomUUID());
        inactive.deactivate();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(inactive));
        assertInactive();

        Customer blocked = activeCustomer(companyId, user.userId(), UUID.randomUUID());
        blocked.block();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(blocked));
        assertInactive();
    }

    @Test
    void customerOrderCommandContainsNoClientSuppliedCustomerId() {
        assertThat(java.util.Arrays.stream(
                CreateCustomerOrderCommand.class.getRecordComponents())
                .map(component -> component.getName()))
                .doesNotContain("customerId", "appUserId", "guestCustomerData");
    }

    private void assertUnavailable() {
        assertThatThrownBy(() -> service.createOrder(
                new CreateCustomerOrderCommand(pricingRequest, null, null)))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    private void assertInactive() {
        assertThatThrownBy(() -> service.createOrder(
                new CreateCustomerOrderCommand(pricingRequest, null, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Customer account is not active");
    }

    private static Customer activeCustomer(UUID companyId, UUID appUserId, UUID id)
            throws Exception {
        Customer customer = customer(companyId, appUserId, id);
        customer.activate();
        return customer;
    }

    private static Customer customer(UUID companyId, UUID appUserId, UUID id)
            throws Exception {
        Customer customer = new Customer(
                companyId, appUserId, "Customer", "+966500000010", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(customer, id);
        return customer;
    }

    private static OrderPricingRequest pricingRequest(CurrentUser user) {
        CreateOrderCommand command = new CreateOrderCommand(
                UUID.randomUUID(), null, UUID.randomUUID(), null,
                "CUSTOMER-" + UUID.randomUUID(), OrderType.PICKUP, null,
                List.of(new CreateOrderItemCommand(
                        UUID.randomUUID(), 1, List.of(), List.of())));
        return new OrderPricingRequest(user.ikalCompanyId(), command, user,
                LocalDate.of(2026, 7, 14), List.of(), null,
                new ServerResolvedTaxRule(BigDecimal.ZERO, false));
    }
}
