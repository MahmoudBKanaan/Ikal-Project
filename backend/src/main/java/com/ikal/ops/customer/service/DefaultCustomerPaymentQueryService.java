package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerPaymentResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerPaymentQueryService implements CustomerPaymentQueryService {
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    public DefaultCustomerPaymentQueryService(CustomerRepository customerRepository,
            OrderRepository orderRepository, PaymentRepository paymentRepository) {
        this.customerRepository = Objects.requireNonNull(customerRepository);
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerPaymentResponse getLatestPayment(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository
                .findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(DefaultCustomerPaymentQueryService::unavailable);
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .filter(candidate -> candidate.belongsToCustomer(customer.getId()))
                .orElseThrow(DefaultCustomerPaymentQueryService::unavailable);

        return paymentRepository
                .findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        orderId, user.ikalCompanyId())
                .map(CustomerPaymentResponse::from)
                .orElseGet(() -> CustomerPaymentResponse.notStarted(order));
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
