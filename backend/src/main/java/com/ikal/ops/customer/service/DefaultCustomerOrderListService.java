package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.dto.CustomerOrderSummary;
import com.ikal.ops.order.dto.CustomerOrderSearchQuery;
import com.ikal.ops.order.repository.CustomerOrderReadRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerOrderListService implements CustomerOrderListService {
    private final CustomerRepository customerRepository;
    private final CustomerOrderReadRepository orderRepository;

    public DefaultCustomerOrderListService(
            CustomerRepository customerRepository, CustomerOrderReadRepository orderRepository) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerOrderSummary> search(
            CustomerOrderSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        return orderRepository.searchByCustomerId(
                user.ikalCompanyId(), customer.getId(), query);
    }
}
