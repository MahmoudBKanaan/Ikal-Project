package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.integration.LocalPushNotificationGateway;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

@Tag("unit")
class CustomerPushDeliveryServiceTest {

    @Test
    void rendersEachDeviceInItsRegisteredAppLanguageAndRecordsDelivery() throws Exception {
        StubJdbcTemplate jdbc = new StubJdbcTemplate();
        UUID customerId = UUID.randomUUID();
        jdbc.devices.add(device(UUID.randomUUID(), "ExpoPushToken[english]", "en"));
        jdbc.devices.add(device(UUID.randomUUID(), "ExpoPushToken[arabic]", "ar"));
        NotificationTemplateLookupService lookup = mock(NotificationTemplateLookupService.class);
        when(lookup.getActive("ORDER_COMPLETED_PUSH", NotificationChannel.PUSH)).thenReturn(
                new NotificationTemplate("ORDER_COMPLETED_PUSH", "Order completed", "اكتمل طلبك",
                        "Thank you.", "شكرًا لك.", NotificationChannel.PUSH));
        LocalPushNotificationGateway gateway = new LocalPushNotificationGateway();
        Notification notification = mock(Notification.class);
        UUID notificationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(notification.getId()).thenReturn(notificationId);
        when(notification.getRecipientUserId()).thenReturn(userId);
        CustomerPushDeliveryService service = new CustomerPushDeliveryService(jdbc, lookup,
                new DefaultLocalizedNotificationRenderer(), mock(InAppNotificationCreationService.class),
                gateway);

        service.deliver(notification, customerId, "ORDER_COMPLETED_PUSH", Map.of(),
                Map.of("type", "ORDER", "orderId", "order-1"));

        assertThat(gateway.delivered()).extracting(request -> request.title())
                .containsExactly("Order completed", "اكتمل طلبك");
        assertThat(gateway.delivered()).allSatisfy(request ->
                assertThat(request.data()).containsEntry("orderId", "order-1"));
        assertThat(jdbc.deliveryRecords).hasSize(2);
    }

    @Test
    void missingPreferenceDefaultsToEnabled() {
        StubJdbcTemplate jdbc = new StubJdbcTemplate();
        jdbc.preferenceEnabled = true;
        CustomerPushDeliveryService service = new CustomerPushDeliveryService(jdbc,
                mock(NotificationTemplateLookupService.class),
                new DefaultLocalizedNotificationRenderer(), mock(InAppNotificationCreationService.class),
                new LocalPushNotificationGateway());

        assertThat(service.notificationsEnabled(UUID.randomUUID())).isTrue();
    }

    private static ResultSet device(UUID id, String token, String locale) throws SQLException {
        ResultSet result = mock(ResultSet.class);
        when(result.getObject("id", UUID.class)).thenReturn(id);
        when(result.getString("expo_push_token")).thenReturn(token);
        when(result.getString("locale")).thenReturn(locale);
        return result;
    }

    private static final class StubJdbcTemplate extends JdbcTemplate {
        private final List<ResultSet> devices = new ArrayList<>();
        private final List<Object[]> deliveryRecords = new ArrayList<>();
        private boolean preferenceEnabled = true;

        @Override
        public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
            if (!sql.contains("customer_push_devices")) {
                return List.of();
            }
            return devices.stream().map(result -> {
                try {
                    return mapper.mapRow(result, 0);
                } catch (SQLException exception) {
                    throw new IllegalStateException(exception);
                }
            }).toList();
        }

        @Override
        public int update(String sql, Object... args) {
            if (sql.contains("notification_push_deliveries")) {
                deliveryRecords.add(args);
            }
            return 1;
        }

        @Override
        public <T> T queryForObject(String sql, Class<T> requiredType, Object... args) {
            return requiredType.cast(preferenceEnabled);
        }
    }
}
