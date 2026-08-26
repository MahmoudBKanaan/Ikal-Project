package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerPaymentCardBrand;
import com.ikal.ops.customer.domain.CustomerPaymentMethod;
import com.ikal.ops.customer.repository.CustomerPaymentMethodRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Optional;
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
class DefaultCustomerPaymentMethodServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerPaymentMethodRepository paymentMethodRepository;
    @Mock private Customer customer;

    private DefaultCustomerPaymentMethodService service;
    private CurrentUser user;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        service = new DefaultCustomerPaymentMethodService(
                customerRepository, paymentMethodRepository);
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(),
                "customer", Set.of(), Set.of());
        customerId = UUID.randomUUID();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getId()).thenReturn(customerId);
        when(customer.belongsToIkalCompany(user.ikalCompanyId())).thenReturn(true);
    }

    @Test
    void listsOnlyMethodsOwnedByResolvedCustomer() {
        CustomerPaymentMethod method = method(customerId, true);
        when(paymentMethodRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultMethodDescCreatedAtAsc(
                        customerId)).thenReturn(List.of(method));

        assertThat(service.list(user)).containsExactly(method);
    }

    @Test
    void switchesDefaultAfterClearingAndFlushingPreviousMethod() {
        UUID id = UUID.randomUUID();
        CustomerPaymentMethod previous = method(customerId, true);
        CustomerPaymentMethod selected = method(customerId, false);
        when(paymentMethodRepository.findByIdAndDeletedAtIsNull(id))
                .thenReturn(Optional.of(selected));
        when(paymentMethodRepository
                .findByCustomerIdAndDefaultMethodTrueAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(previous));
        when(paymentMethodRepository.save(selected)).thenReturn(selected);

        assertThat(service.makeDefault(id, user)).isSameAs(selected);
        assertThat(previous.isDefaultMethod()).isFalse();
        assertThat(selected.isDefaultMethod()).isTrue();
        verify(paymentMethodRepository).saveAndFlush(previous);
    }

    @Test
    void softDeletesDefaultAndPromotesNextActiveMethod() {
        UUID id = UUID.randomUUID();
        CustomerPaymentMethod removed = method(customerId, true);
        CustomerPaymentMethod next = method(customerId, false);
        when(paymentMethodRepository.findByIdAndDeletedAtIsNull(id))
                .thenReturn(Optional.of(removed));
        when(paymentMethodRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultMethodDescCreatedAtAsc(
                        customerId)).thenReturn(List.of(next));

        service.delete(id, user);

        assertThat(removed.isDeleted()).isTrue();
        assertThat(next.isDefaultMethod()).isTrue();
        verify(paymentMethodRepository).saveAndFlush(removed);
        verify(paymentMethodRepository).save(next);
    }

    @Test
    void concealsMethodsOwnedByAnotherCustomer() {
        UUID id = UUID.randomUUID();
        when(paymentMethodRepository.findByIdAndDeletedAtIsNull(id))
                .thenReturn(Optional.of(method(UUID.randomUUID(), false)));

        assertThatThrownBy(() -> service.delete(id, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(paymentMethodRepository, never()).saveAndFlush(any());
    }

    private CustomerPaymentMethod method(UUID owner, boolean defaultMethod) {
        return new CustomerPaymentMethod(user.ikalCompanyId(), owner, "MOYASAR",
                "pm_01JTEST", PaymentMethod.MADA, CustomerPaymentCardBrand.MADA,
                "4242", 8, 2029, defaultMethod);
    }
}
