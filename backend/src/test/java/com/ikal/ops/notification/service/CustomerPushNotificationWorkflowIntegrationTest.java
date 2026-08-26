package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.integration.LocalPushNotificationGateway;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.OrderKitchenStatusTransition;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

@Tag("integration")
class CustomerPushNotificationWorkflowIntegrationTest {
    @Test
    void completedEventRendersArabicAndReachesTheLocalProvider() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Order order = mock(Order.class);
        when(order.isDeleted()).thenReturn(false);
        when(order.getCustomerId()).thenReturn(customerId);
        when(order.getOrderType()).thenReturn(OrderType.DELIVERY);
        OrderRepository orders = mock(OrderRepository.class);
        when(orders.findById(orderId)).thenReturn(Optional.of(order));
        Customer customer = mock(Customer.class);
        when(customer.hasAppUser()).thenReturn(true);
        when(customer.getId()).thenReturn(customerId);
        CustomerRepository customers = mock(CustomerRepository.class);
        when(customers.findByIdAndDeletedAtIsNull(customerId)).thenReturn(Optional.of(customer));
        Notification notification = mock(Notification.class);
        when(notification.getId()).thenReturn(UUID.randomUUID());
        when(notification.getRecipientUserId()).thenReturn(userId);
        InAppNotificationCreationService creation = mock(InAppNotificationCreationService.class);
        when(creation.create(any(), any())).thenReturn(notification);
        NotificationTemplateLookupService templates = (code, channel) -> channel == NotificationChannel.PUSH
                ? new NotificationTemplate(code, "Order completed", "اكتمل طلبك",
                        "Thank you.", "شكرًا لك.", channel)
                : new NotificationTemplate(code, "Order update", "تحديث الطلب",
                        "Order update", "تحديث الطلب", channel);
        LocalPushNotificationGateway gateway = new LocalPushNotificationGateway();
        WorkflowJdbcTemplate jdbc = new WorkflowJdbcTemplate(customerId);
        CustomerPushDeliveryService delivery = new CustomerPushDeliveryService(jdbc, templates,
                new DefaultLocalizedNotificationRenderer(), creation, gateway);
        OrderStatusNotificationListener listener = new OrderStatusNotificationListener(
                orders, customers, templates, new DefaultLocalizedNotificationRenderer(),
                creation, delivery);

        listener.onOrderStatusTransition(new OrderKitchenStatusTransition(orderId,
                UUID.randomUUID(), OrderStatus.OUT_FOR_DELIVERY, OrderStatus.COMPLETED,
                UUID.randomUUID(), Instant.now()));

        assertThat(gateway.delivered()).singleElement().satisfies(request -> {
            assertThat(request.title()).isEqualTo("اكتمل طلبك");
            assertThat(request.message()).isEqualTo("شكرًا لك.");
            assertThat(request.data()).containsEntry("orderId", orderId.toString());
        });
        assertThat(jdbc.recordedDeliveries).isEqualTo(1);
    }

    private static final class WorkflowJdbcTemplate extends JdbcTemplate {
        private final UUID customerId;
        private int recordedDeliveries;

        private WorkflowJdbcTemplate(UUID customerId) {
            this.customerId = customerId;
        }

        @Override
        public <T> T queryForObject(String sql, Class<T> requiredType, Object... args) {
            return requiredType.cast(Boolean.TRUE);
        }

        @Override
        public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
            if (!sql.contains("customer_push_devices") || !customerId.equals(args[0])) {
                return List.of();
            }
            ResultSet row = mock(ResultSet.class);
            try {
                when(row.getObject("id", UUID.class)).thenReturn(UUID.randomUUID());
                when(row.getString("expo_push_token")).thenReturn("ExpoPushToken[arabic-device]");
                when(row.getString("locale")).thenReturn("ar");
                return List.of(mapper.mapRow(row, 0));
            } catch (SQLException exception) {
                throw new IllegalStateException(exception);
            }
        }

        @Override
        public int update(String sql, Object... args) {
            if (sql.contains("notification_push_deliveries")) {
                recordedDeliveries++;
            }
            return 1;
        }
    }
}
