package com.ikal.ops.order.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.BlacklistOrderContext;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.customer.service.BlacklistManagementService;
import com.ikal.ops.customer.repository.CustomerAddressRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateCustomerOrderCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import com.ikal.ops.order.dto.OrderDeliveryAddressSnapshot;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Resolves customer ownership from the authenticated user; supplied customer IDs are impossible. */
@Service
public class DefaultCustomerOrderCreationService implements CustomerOrderCreationService {
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final OrderCreationService orderCreationService;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final DeliveryServiceabilityService serviceability;
    private final OrderIssuingLegalEntityResolver legalEntityResolver;
    private final Clock clock;
    private final BlacklistManagementService blacklist;
    private OrderLoyaltyLifecycleService loyalty = OrderLoyaltyLifecycleService.NONE;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultCustomerOrderCreationService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            OrderCreationService orderCreationService,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            DeliveryServiceabilityService serviceability,
            OrderIssuingLegalEntityResolver legalEntityResolver,
            BlacklistManagementService blacklist) {
        this(customerRepository, addressRepository, orderCreationService, orderRepository,
                paymentRepository, serviceability, legalEntityResolver, Clock.systemUTC(), blacklist);
    }

    DefaultCustomerOrderCreationService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            OrderCreationService orderCreationService,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            Clock clock) {
        this(customerRepository, addressRepository, orderCreationService, orderRepository,
                paymentRepository, null, null, clock);
    }

    DefaultCustomerOrderCreationService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            OrderCreationService orderCreationService,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            DeliveryServiceabilityService serviceability,
            Clock clock) {
        this(customerRepository, addressRepository, orderCreationService, orderRepository,
                paymentRepository, serviceability, null, clock);
    }

    DefaultCustomerOrderCreationService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            OrderCreationService orderCreationService,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            DeliveryServiceabilityService serviceability,
            OrderIssuingLegalEntityResolver legalEntityResolver,
            Clock clock) {
        this(customerRepository, addressRepository, orderCreationService, orderRepository,
                paymentRepository, serviceability, legalEntityResolver, clock, null);
    }

    DefaultCustomerOrderCreationService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            OrderCreationService orderCreationService,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            DeliveryServiceabilityService serviceability,
            OrderIssuingLegalEntityResolver legalEntityResolver,
            Clock clock,
            BlacklistManagementService blacklist) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.addressRepository = Objects.requireNonNull(
                addressRepository, "addressRepository is required");
        this.orderCreationService = Objects.requireNonNull(
                orderCreationService, "orderCreationService is required");
        this.orderRepository = Objects.requireNonNull(
                orderRepository, "orderRepository is required");
        this.paymentRepository = Objects.requireNonNull(
                paymentRepository, "paymentRepository is required");
        this.serviceability = serviceability;
        this.legalEntityResolver = legalEntityResolver;
        this.clock = Objects.requireNonNull(clock, "clock is required");
        this.blacklist = blacklist;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setLoyalty(OrderLoyaltyLifecycleService loyalty) {
        this.loyalty = Objects.requireNonNull(loyalty, "loyalty is required");
    }

    @Override
    @Transactional
    public Order createOrder(CreateCustomerOrderCommand command) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser user = command.pricingRequest().user();
        Customer customer = customerRepository
                .findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new IllegalStateException("Customer account is not active");
        }
        OrderDeliveryAddressSnapshot deliveryAddress = resolveDeliveryAddress(
                customer, command);
        PaymentMethod paymentMethod = requireSupportedPaymentMethod(command.paymentMethod());
        UUID legalEntityId = requireLegalEntity(command);
        requireEligibleToOrder(customer.getId(), legalEntityId, command);
        Order order = orderCreationService.create(new CreatePricedOrderRequest(
                command.pricingRequest(), legalEntityId, command.kitchenId(),
                customer.getId(), null, deliveryAddress));
        if (order.getGrandTotal().signum() > 0) {
            Payment payment = new Payment(user.ikalCompanyId(), order.getId(), paymentMethod,
                    order.getGrandTotal(), order.getCurrency(), null, null, null);
            payment.markCreated(user.userId());
            paymentRepository.saveAndFlush(payment);
        }
        order.place(clock.instant());
        order.markUpdated(user.userId());
        orderRepository.save(order);
        loyalty.captureForOrder(order, user.userId());
        return order;
    }

    private OrderDeliveryAddressSnapshot resolveDeliveryAddress(
            Customer customer, CreateCustomerOrderCommand command) {
        OrderType orderType = command.pricingRequest().command().orderType();
        if (orderType != OrderType.DELIVERY) {
            if (command.deliveryAddressId() != null) {
                throw new IllegalArgumentException(
                        "deliveryAddressId is allowed only for delivery orders");
            }
            return null;
        }
        if (command.deliveryAddressId() == null) {
            throw new IllegalArgumentException("deliveryAddressId is required for delivery orders");
        }
        UUID outletId = command.pricingRequest().command().outletId();
        if (outletId == null) {
            throw new IllegalArgumentException("outletId is required for delivery orders");
        }
        if (serviceability != null) {
            return serviceability.requireDeliverable(
                    customer.getId(), outletId, command.deliveryAddressId());
        }
        return addressRepository.findByIdAndDeletedAtIsNull(command.deliveryAddressId())
                .filter(address -> address.belongsToCustomer(customer.getId()))
                .filter(address -> address.isResolvedForDelivery())
                .map(OrderDeliveryAddressSnapshot::from)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customerAddress"));
    }

    private void requireEligibleToOrder(
            UUID customerId, UUID legalEntityId, CreateCustomerOrderCommand command) {
        if (blacklist == null) {
            return;
        }
        var pricing = command.pricingRequest();
        var orderCommand = pricing.command();
        blacklist.requireEligibleToOrder(
                customerId,
                new BlacklistOrderContext(
                        pricing.ikalCompanyId(),
                        legalEntityId,
                        orderCommand.brandId(),
                        orderCommand.outletId(),
                        command.kitchenId(),
                        orderCommand.salesChannelId()),
                pricing.user());
    }

    private UUID requireLegalEntity(CreateCustomerOrderCommand command) {
        if (legalEntityResolver == null) {
            throw new IllegalStateException("legal entity resolver is required");
        }
        return legalEntityResolver.resolve(
                command.pricingRequest().ikalCompanyId(),
                command.pricingRequest().command().brandId(),
                command.pricingRequest().command().outletId());
    }

    private static PaymentMethod requireSupportedPaymentMethod(PaymentMethod paymentMethod) {
        if (paymentMethod != PaymentMethod.CASH) {
            throw new IllegalArgumentException("paymentMethod is unavailable");
        }
        return paymentMethod;
    }
}
