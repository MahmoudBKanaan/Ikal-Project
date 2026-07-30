package com.ikal.ops.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.command.CreatePaymentIntentCommand;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentIntentResult;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderPaymentIntentRequest;
import com.ikal.ops.payment.integration.ProviderPaymentIntentResult;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultPaymentIntentServiceTest {
    @Mock private CustomerRepository customers;
    @Mock private OrderRepository orders;
    @Mock private PaymentRepository payments;
    @Mock private PaymentProviderRegistry providers;
    @Mock private PaymentProvider provider;
    @Mock private Customer customer;
    @Mock private Order order;

    @Test
    void createsHostedIntentFromOwnedOrdersAuthoritativeMoney() throws Exception {
        CurrentUser user = user();
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        URI returnUrl = URI.create("https://ikal.example/payment-return");
        URI checkoutUrl = URI.create("https://provider.example/checkout/1");
        CreatePaymentIntentCommand command = new CreatePaymentIntentCommand(
                orderId, PaymentMethod.MADA, "MOYASAR", returnUrl);
        ownedOrder(user, customerId, orderId, OrderStatus.DRAFT);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.providerCode()).thenReturn("MOYASAR");
        when(payments.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            setId(payment, paymentId);
            return payment;
        });
        when(provider.createPaymentIntent(any())).thenReturn(
                new ProviderPaymentIntentResult("provider-pay-1", "provider-ref-1", checkoutUrl));

        PaymentIntentResult result = service().createPaymentIntent(command, user);

        assertThat(result).isEqualTo(
                new PaymentIntentResult(paymentId, PaymentStatus.INITIATED, checkoutUrl));
        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(payments).save(saved.capture());
        assertThat(saved.getValue().getAmount()).isEqualByComparingTo("42.5000");
        assertThat(saved.getValue().getCurrency()).isEqualTo("SAR");
        assertThat(saved.getValue().getProviderPaymentId()).isEqualTo("provider-pay-1");
        verify(provider).createPaymentIntent(new ProviderPaymentIntentRequest(
                paymentId, orderId, new BigDecimal("42.5000"), "SAR",
                PaymentMethod.MADA, returnUrl));
    }

    @Test
    void hidesMissingCrossTenantAndAnotherCustomersOrdersBeforeProviderCall() {
        CurrentUser user = user();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getStatus()).thenReturn(CustomerStatus.ACTIVE);
        when(customer.getId()).thenReturn(UUID.randomUUID());
        UUID orderId = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                orderId, user.ikalCompanyId())).thenReturn(Optional.of(order));
        when(order.belongsToCustomer(any())).thenReturn(false);

        assertThatThrownBy(() -> service().createPaymentIntent(command(orderId), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(providers, never()).require(any());
        verify(payments, never()).saveAndFlush(any());
    }

    @Test
    void rejectsFulfilledOrderBeforeCreatingPayment() {
        CurrentUser user = user();
        UUID orderId = UUID.randomUUID();
        ownedOrder(user, UUID.randomUUID(), orderId, OrderStatus.COMPLETED);

        assertThatThrownBy(() -> service().createPaymentIntent(command(orderId), user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot start payment from COMPLETED");
        verify(payments, never()).saveAndFlush(any());
        verify(providers, never()).require(any());
    }

    @Test
    void rejectsInactiveCustomerBeforeOrderOrProviderAccess() {
        CurrentUser user = user();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getStatus()).thenReturn(CustomerStatus.INACTIVE);

        assertThatThrownBy(() -> service().createPaymentIntent(
                command(UUID.randomUUID()), user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Customer account is not active");
        verify(orders, never()).findByIdAndIkalCompanyIdAndDeletedAtIsNull(any(), any());
        verify(providers, never()).require(any());
        verify(payments, never()).saveAndFlush(any());
    }

    @Test
    void clientCommandCannotSupplyAmountCurrencyStatusOrProviderIdentifiers() {
        assertThat(CreatePaymentIntentCommand.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .containsExactly("orderId", "method", "providerCode", "returnUrl")
                .doesNotContain("amount", "currency", "status", "providerPaymentId",
                        "providerReference", "cardNumber", "cvv");
    }

    private void ownedOrder(
            CurrentUser user, UUID customerId, UUID orderId, OrderStatus status) {
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getStatus()).thenReturn(CustomerStatus.ACTIVE);
        when(customer.getId()).thenReturn(customerId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                orderId, user.ikalCompanyId())).thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(true);
        when(order.getStatus()).thenReturn(status);
        if (status == OrderStatus.DRAFT || status == OrderStatus.PLACED) {
            when(order.getId()).thenReturn(orderId);
            when(order.getGrandTotal()).thenReturn(new BigDecimal("42.5000"));
            when(order.getCurrency()).thenReturn("SAR");
        }
    }

    private DefaultPaymentIntentService service() {
        return new DefaultPaymentIntentService(customers, orders, payments, providers);
    }

    private static CreatePaymentIntentCommand command(UUID orderId) {
        return new CreatePaymentIntentCommand(orderId, PaymentMethod.CARD,
                "MOYASAR", URI.create("https://ikal.example/payment-return"));
    }

    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(),
                "customer", Set.of(), Set.of());
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
