package com.ikal.ops.payment.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.command.CreatePaymentIntentCommand;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.dto.PaymentIntentResult;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderPaymentIntentRequest;
import com.ikal.ops.payment.integration.ProviderPaymentIntentResult;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultPaymentIntentService implements PaymentIntentService {
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentProviderRegistry providerRegistry;

    public DefaultPaymentIntentService(CustomerRepository customerRepository,
            OrderRepository orderRepository, PaymentRepository paymentRepository,
            PaymentProviderRegistry providerRegistry) {
        this.customerRepository = Objects.requireNonNull(customerRepository);
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.providerRegistry = Objects.requireNonNull(providerRegistry);
    }

    @Override
    @Transactional
    public PaymentIntentResult createPaymentIntent(
            CreatePaymentIntentCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository
                .findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(DefaultPaymentIntentService::unavailable);
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new IllegalStateException("Customer account is not active");
        }
        Order order = orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        command.orderId(), user.ikalCompanyId())
                .filter(candidate -> candidate.belongsToCustomer(customer.getId()))
                .orElseThrow(DefaultPaymentIntentService::unavailable);
        if (order.getStatus() != OrderStatus.DRAFT && order.getStatus() != OrderStatus.PLACED) {
            throw new IllegalStateException(
                    "order cannot start payment from " + order.getStatus());
        }

        PaymentProvider provider = providerRegistry.require(command.providerCode());
        Payment payment = new Payment(user.ikalCompanyId(), order.getId(), command.method(),
                order.getGrandTotal(), order.getCurrency(), provider.providerCode(), null, null);
        payment.markCreated(user.userId());
        Payment persisted = paymentRepository.saveAndFlush(payment);
        if (persisted.getId() == null) {
            throw new IllegalStateException("payment persistence did not return an id");
        }

        ProviderPaymentIntentResult providerResult = Objects.requireNonNull(
                provider.createPaymentIntent(new ProviderPaymentIntentRequest(
                        persisted.getId(), order.getId(), order.getGrandTotal(),
                        order.getCurrency(), command.method(), command.returnUrl())),
                "provider payment intent result is required");
        persisted.updateProviderReferences(
                providerResult.providerPaymentId(), providerResult.providerReference());
        paymentRepository.save(persisted);
        return new PaymentIntentResult(
                persisted.getId(), persisted.getStatus(), providerResult.checkoutUrl());
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
