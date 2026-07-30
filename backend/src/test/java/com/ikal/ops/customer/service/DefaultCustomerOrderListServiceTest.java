package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.dto.CustomerOrderSummary;
import com.ikal.ops.order.dto.CustomerOrderSearchQuery;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.CustomerOrderReadRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerOrderListServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerOrderReadRepository orderRepository;
    @Mock private Customer customer;

    @Test
    void listsOrdersOnlyByServerResolvedCustomerId() {
        UUID customerId = UUID.randomUUID();
        CurrentUser user = user();
        PaginationRequest pagination = new PaginationRequest(1, 20);
        PageResponse<CustomerOrderSummary> expected = PageResponse.emptyPage(pagination);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        CustomerOrderSearchQuery query = new CustomerOrderSearchQuery(
                UUID.randomUUID(), OrderStatus.COMPLETED, null, null, null, pagination);
        when(orderRepository.searchByCustomerId(
                user.ikalCompanyId(), customerId, query)).thenReturn(expected);

        assertThat(new DefaultCustomerOrderListService(customerRepository, orderRepository)
                .search(query, user)).isSameAs(expected);
        verify(orderRepository).searchByCustomerId(user.ikalCompanyId(), customerId, query);
    }

    @Test
    void rejectsCrossCompanyCustomerWithoutQueryingOrders() {
        CurrentUser user = user();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> new DefaultCustomerOrderListService(
                customerRepository, orderRepository).search(
                        CustomerOrderSearchQuery.unfiltered(PaginationRequest.defaults()), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orderRepository, org.mockito.Mockito.never())
                .searchByCustomerId(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any());
    }

    private static CurrentUser user() {
        return new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
    }
}
