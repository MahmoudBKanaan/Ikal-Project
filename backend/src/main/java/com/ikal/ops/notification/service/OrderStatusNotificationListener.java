package com.ikal.ops.notification.service;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.notification.command.CreateInAppNotificationCommand;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.NotificationType;
import com.ikal.ops.notification.dto.LocalizedNotificationContent;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.OrderKitchenStatusTransition;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Creates customer-visible in-app notifications for useful kitchen order milestones. */
@Component
public class OrderStatusNotificationListener {
    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final NotificationTemplateLookupService templateLookupService;
    private final LocalizedNotificationRenderer renderer;
    private final InAppNotificationCreationService creationService;

    public OrderStatusNotificationListener(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            NotificationTemplateLookupService templateLookupService,
            LocalizedNotificationRenderer renderer,
            InAppNotificationCreationService creationService) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.templateLookupService = Objects.requireNonNull(
                templateLookupService, "templateLookupService is required");
        this.renderer = Objects.requireNonNull(renderer, "renderer is required");
        this.creationService = Objects.requireNonNull(
                creationService, "creationService is required");
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderStatusTransition(OrderKitchenStatusTransition transition) {
        OrderKitchenStatusTransition event = Objects.requireNonNull(
                transition, "transition is required");
        String templateCode = templateCode(event.toStatus());
        if (templateCode == null) {
            return;
        }
        Order order = orderRepository.findById(event.orderId())
                .filter(candidate -> !candidate.isDeleted())
                .orElse(null);
        if (order == null || order.getCustomerId() == null) {
            return;
        }
        Customer customer = customerRepository.findByIdAndDeletedAtIsNull(order.getCustomerId())
                .filter(Customer::hasAppUser)
                .orElse(null);
        if (customer == null) {
            return;
        }

        NotificationTemplate template = templateLookupService.getActive(
                templateCode, NotificationChannel.IN_APP);
        Map<String, String> variables = Map.of("orderId", event.orderId().toString());
        LocalizedNotificationContent english = renderer.render(template, "en", variables);
        LocalizedNotificationContent arabic = renderer.render(template, "ar", variables);
        creationService.create(new CreateInAppNotificationCommand(
                customer.getAppUserId(), NotificationType.ORDER,
                english.title(), arabic.title(), english.message(), arabic.message()),
                event.actorId());
    }

    private static String templateCode(OrderStatus status) {
        return switch (status) {
            case PREPARING -> "ORDER_PREPARING_IN_APP";
            case READY -> "ORDER_READY_IN_APP";
            case COMPLETED -> "ORDER_COMPLETED_IN_APP";
            default -> null;
        };
    }
}
