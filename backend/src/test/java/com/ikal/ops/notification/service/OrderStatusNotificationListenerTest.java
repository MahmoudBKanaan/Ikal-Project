package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.notification.command.CreateInAppNotificationCommand;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.NotificationType;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.OrderKitchenStatusTransition;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class OrderStatusNotificationListenerTest {
    @Mock private OrderRepository orders;
    @Mock private CustomerRepository customers;
    @Mock private NotificationTemplateLookupService templates;
    @Mock private InAppNotificationCreationService creation;

    @Test
    void createsBilingualInAppNotificationForUsefulCustomerMilestone() {
        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID appUserId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Order order = org.mockito.Mockito.mock(Order.class);
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        when(order.getCustomerId()).thenReturn(customerId);
        when(customers.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(customer.hasAppUser()).thenReturn(true);
        when(customer.getAppUserId()).thenReturn(appUserId);
        when(orders.findById(orderId)).thenReturn(Optional.of(order));
        NotificationTemplate template = template("ORDER_READY_IN_APP");
        when(templates.getActive("ORDER_READY_IN_APP", NotificationChannel.IN_APP))
                .thenReturn(template);

        listener().onOrderStatusTransition(event(
                orderId, actorId, OrderStatus.PREPARING, OrderStatus.READY));

        ArgumentCaptor<CreateInAppNotificationCommand> command =
                ArgumentCaptor.forClass(CreateInAppNotificationCommand.class);
        verify(creation).create(command.capture(), org.mockito.ArgumentMatchers.eq(actorId));
        assertThat(command.getValue().recipientUserId()).isEqualTo(appUserId);
        assertThat(command.getValue().type()).isEqualTo(NotificationType.ORDER);
        assertThat(command.getValue().titleEn()).isEqualTo("Order is ready");
        assertThat(command.getValue().titleAr()).isEqualTo("الطلب جاهز");
        assertThat(command.getValue().messageEn())
                .isEqualTo("Order " + orderId + " is ready.");
        assertThat(command.getValue().messageAr())
                .isEqualTo("طلبك " + orderId + " جاهز.");
    }

    @Test
    void mapsPreparingReadyAndCompletedToActiveInAppTemplates() {
        assertTemplateLookup(OrderStatus.PREPARING, "ORDER_PREPARING_IN_APP");
        assertTemplateLookup(OrderStatus.READY, "ORDER_READY_IN_APP");
        assertTemplateLookup(OrderStatus.COMPLETED, "ORDER_COMPLETED_IN_APP");
    }

    @Test
    void skipsInternalRoutingStateGuestOrdersAndCustomersWithoutLogin() {
        listener().onOrderStatusTransition(event(UUID.randomUUID(), UUID.randomUUID(),
                OrderStatus.ACCEPTED, OrderStatus.SENT_TO_KITCHEN));
        verifyNoInteractions(orders, customers, templates, creation);

        UUID guestOrderId = UUID.randomUUID();
        Order guest = org.mockito.Mockito.mock(Order.class);
        when(orders.findById(guestOrderId)).thenReturn(Optional.of(guest));
        when(guest.getCustomerId()).thenReturn(null);
        listener().onOrderStatusTransition(event(guestOrderId, UUID.randomUUID(),
                OrderStatus.PREPARING, OrderStatus.READY));
        verifyNoInteractions(customers, templates, creation);

        UUID accountOrderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        Order accountOrder = org.mockito.Mockito.mock(Order.class);
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        when(accountOrder.getCustomerId()).thenReturn(customerId);
        when(orders.findById(accountOrderId)).thenReturn(Optional.of(accountOrder));
        when(customers.findByIdAndDeletedAtIsNull(customerId)).thenReturn(Optional.of(customer));
        when(customer.hasAppUser()).thenReturn(false);
        listener().onOrderStatusTransition(event(accountOrderId, UUID.randomUUID(),
                OrderStatus.PREPARING, OrderStatus.READY));
        verify(templates, never()).getActive(any(), any());
        verify(creation, never()).create(any(), any());
    }

    @Test
    void listenerRunsAfterOrderCommitAndTemplatesAreSeeded() throws Exception {
        TransactionalEventListener annotation = OrderStatusNotificationListener.class
                .getMethod("onOrderStatusTransition", OrderKitchenStatusTransition.class)
                .getAnnotation(TransactionalEventListener.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.phase()).isEqualTo(TransactionPhase.AFTER_COMMIT);

        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V124__seed_order_status_notification_templates.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(migration)
                .contains("ORDER_PREPARING_IN_APP")
                .contains("ORDER_READY_IN_APP")
                .contains("ORDER_COMPLETED_IN_APP")
                .contains("'IN_APP', 'ACTIVE'")
                .contains("ON CONFLICT (code) DO NOTHING");
    }

    private void assertTemplateLookup(OrderStatus status, String code) {
        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        Order order = org.mockito.Mockito.mock(Order.class);
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        when(order.getCustomerId()).thenReturn(customerId);
        when(orders.findById(orderId)).thenReturn(Optional.of(order));
        when(customers.findByIdAndDeletedAtIsNull(customerId)).thenReturn(Optional.of(customer));
        when(customer.hasAppUser()).thenReturn(true);
        when(customer.getAppUserId()).thenReturn(UUID.randomUUID());
        when(templates.getActive(code, NotificationChannel.IN_APP)).thenReturn(template(code));

        listener().onOrderStatusTransition(event(orderId, UUID.randomUUID(),
                OrderStatus.SENT_TO_KITCHEN, status));

        verify(templates).getActive(code, NotificationChannel.IN_APP);
    }

    private OrderStatusNotificationListener listener() {
        return new OrderStatusNotificationListener(orders, customers, templates,
                new DefaultLocalizedNotificationRenderer(), creation);
    }

    private static NotificationTemplate template(String code) {
        return new NotificationTemplate(code, "Order is ready", "الطلب جاهز",
                "Order {{orderId}} is ready.", "طلبك {{orderId}} جاهز.",
                NotificationChannel.IN_APP);
    }

    private static OrderKitchenStatusTransition event(UUID orderId, UUID actorId,
            OrderStatus from, OrderStatus to) {
        return new OrderKitchenStatusTransition(orderId, UUID.randomUUID(), from, to,
                actorId, Instant.parse("2026-07-14T12:00:00Z"));
    }
}
