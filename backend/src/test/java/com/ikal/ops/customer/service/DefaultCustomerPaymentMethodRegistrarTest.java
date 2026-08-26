package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.CustomerPaymentMethod;
import com.ikal.ops.customer.repository.CustomerPaymentMethodRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerPaymentMethodRegistrarTest {
    @Mock private CustomerPaymentMethodRepository repository;
    @Mock private Payment payment;
    @Mock private Order order;

    @Test
    void registersProviderVerifiedCapturedCardAndMakesFirstMethodDefault() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        when(payment.getMethod()).thenReturn(PaymentMethod.MADA);
        when(payment.getProvider()).thenReturn("moyasar");
        when(payment.getIkalCompanyId()).thenReturn(companyId);
        when(order.getCustomerId()).thenReturn(customerId);
        when(repository.findByProviderAndProviderPaymentMethodIdAndDeletedAtIsNull(
                "MOYASAR", "pm_01JTEST")).thenReturn(Optional.empty());
        when(repository.findByCustomerIdAndDefaultMethodTrueAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.empty());

        new DefaultCustomerPaymentMethodRegistrar(repository).registerVerified(
                payment, order, verified(), actorId);

        ArgumentCaptor<CustomerPaymentMethod> saved =
                ArgumentCaptor.forClass(CustomerPaymentMethod.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getProvider()).isEqualTo("MOYASAR");
        assertThat(saved.getValue().getLastFour()).isEqualTo("4242");
        assertThat(saved.getValue().isDefaultMethod()).isTrue();
        assertThat(saved.getValue().getCreatedBy()).isEqualTo(actorId);
    }

    @Test
    void isIdempotentForAnExistingMethodOwnedByTheSameCustomer() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        CustomerPaymentMethod existing = new CustomerPaymentMethod(companyId, customerId,
                "MOYASAR", "pm_01JTEST", PaymentMethod.MADA,
                com.ikal.ops.customer.domain.CustomerPaymentCardBrand.MADA,
                "4242", 8, 2029, true);
        when(payment.getMethod()).thenReturn(PaymentMethod.MADA);
        when(payment.getProvider()).thenReturn("MOYASAR");
        when(payment.getIkalCompanyId()).thenReturn(companyId);
        when(order.getCustomerId()).thenReturn(customerId);
        when(repository.findByProviderAndProviderPaymentMethodIdAndDeletedAtIsNull(
                "MOYASAR", "pm_01JTEST")).thenReturn(Optional.of(existing));

        new DefaultCustomerPaymentMethodRegistrar(repository).registerVerified(
                payment, order, verified(), null);

        verify(repository, never()).save(any());
    }

    @Test
    void refusesToAttachAnExistingProviderTokenToAnotherCustomer() {
        UUID companyId = UUID.randomUUID();
        CustomerPaymentMethod existing = new CustomerPaymentMethod(companyId, UUID.randomUUID(),
                "MOYASAR", "pm_01JTEST", PaymentMethod.MADA,
                com.ikal.ops.customer.domain.CustomerPaymentCardBrand.MADA,
                "4242", 8, 2029, true);
        when(payment.getMethod()).thenReturn(PaymentMethod.MADA);
        when(payment.getProvider()).thenReturn("MOYASAR");
        when(order.getCustomerId()).thenReturn(UUID.randomUUID());
        when(repository.findByProviderAndProviderPaymentMethodIdAndDeletedAtIsNull(
                "MOYASAR", "pm_01JTEST")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> new DefaultCustomerPaymentMethodRegistrar(repository)
                .registerVerified(payment, order, verified(), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void ignoresUncapturedOrNonReusableProviderResponses() {
        new DefaultCustomerPaymentMethodRegistrar(repository).registerVerified(
                payment, order,
                new ProviderPaymentVerification("pay_1", PaymentStatus.AUTHORIZED,
                        new BigDecimal("10.00"), "SAR", null), null);
        verify(repository, never()).save(any());
    }

    private ProviderPaymentVerification verified() {
        return new ProviderPaymentVerification("pay_1", PaymentStatus.CAPTURED,
                new BigDecimal("10.00"), "SAR", null, "pm_01JTEST",
                "mada", "4242", 8, 2029);
    }
}
