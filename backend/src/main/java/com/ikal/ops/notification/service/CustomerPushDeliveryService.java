package com.ikal.ops.notification.service;

import com.ikal.ops.notification.command.CreateInAppNotificationCommand;
import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.NotificationType;
import com.ikal.ops.notification.dto.LocalizedNotificationContent;
import com.ikal.ops.notification.integration.PushNotificationGateway;
import com.ikal.ops.notification.integration.PushNotificationRequest;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerPushDeliveryService {
    private final JdbcTemplate jdbc;
    private final NotificationTemplateLookupService templates;
    private final LocalizedNotificationRenderer renderer;
    private final InAppNotificationCreationService notifications;
    private final PushNotificationGateway gateway;

    public CustomerPushDeliveryService(JdbcTemplate jdbc,
            NotificationTemplateLookupService templates,
            LocalizedNotificationRenderer renderer,
            InAppNotificationCreationService notifications,
            PushNotificationGateway gateway) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.templates = Objects.requireNonNull(templates);
        this.renderer = Objects.requireNonNull(renderer);
        this.notifications = Objects.requireNonNull(notifications);
        this.gateway = Objects.requireNonNull(gateway);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deliver(Notification notification, UUID customerId, String templateCode,
            Map<String, String> variables, Map<String, String> data) {
        Objects.requireNonNull(notification);
        NotificationTemplate template = templates.getActive(templateCode, NotificationChannel.PUSH);
        for (PushDevice device : enabledDevices(customerId)) {
            LocalizedNotificationContent content = renderer.render(template, device.locale(), variables);
            try {
                gateway.deliver(new PushNotificationRequest(notification.getId(),
                        notification.getRecipientUserId(), device.token(), content.title(),
                        content.message(), data));
                record(notification.getId(), device.id(), "SENT", null);
            } catch (RuntimeException exception) {
                record(notification.getId(), device.id(), "FAILED", safeError(exception));
            }
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void broadcastOffer(UUID companyId, UUID brandId, UUID offerId, UUID actorUserId) {
        if (!isActiveBrand(companyId, brandId)) {
            return;
        }
        NotificationTemplate template = templates.getActive("NEW_OFFER_PUSH", NotificationChannel.PUSH);
        List<CustomerRecipient> recipients = jdbc.query("""
                SELECT c.id customer_id, c.app_user_id
                FROM customers c
                LEFT JOIN customer_notification_preferences p ON p.customer_id = c.id
                WHERE c.ikal_company_id = ? AND c.app_user_id IS NOT NULL
                  AND c.status = 'ACTIVE' AND c.deleted_at IS NULL
                  AND COALESCE(p.notifications_enabled, TRUE) = TRUE
                  AND EXISTS (SELECT 1 FROM customer_push_devices d
                              WHERE d.customer_id = c.id AND d.active = TRUE)
                """, (rs, row) -> new CustomerRecipient(
                rs.getObject("customer_id", UUID.class),
                rs.getObject("app_user_id", UUID.class)), companyId);
        for (CustomerRecipient recipient : recipients) {
            LocalizedNotificationContent en = renderer.render(template, "en", Map.of());
            LocalizedNotificationContent ar = renderer.render(template, "ar", Map.of());
            Notification notification = notifications.create(new CreateInAppNotificationCommand(
                    recipient.userId(), NotificationType.MARKETING,
                    en.title(), ar.title(), en.message(), ar.message()), actorUserId);
            deliver(notification, recipient.customerId(), "NEW_OFFER_PUSH", Map.of(),
                    Map.of("type", "OFFER", "offerId", offerId.toString()));
        }
    }

    public boolean notificationsEnabled(UUID customerId) {
        Boolean enabled = jdbc.queryForObject("""
                SELECT COALESCE((SELECT notifications_enabled
                                 FROM customer_notification_preferences
                                 WHERE customer_id = ?), TRUE)
                """, Boolean.class, customerId);
        return Boolean.TRUE.equals(enabled);
    }

    private boolean isActiveBrand(UUID companyId, UUID brandId) {
        if (brandId == null) {
            return false;
        }
        Boolean active = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM brands
                    WHERE id = ? AND ikal_company_id = ?
                      AND deleted_at IS NULL AND status = 'ACTIVE')
                """, Boolean.class, brandId, companyId);
        return Boolean.TRUE.equals(active);
    }

    private List<PushDevice> enabledDevices(UUID customerId) {
        return jdbc.query("""
                SELECT d.id, d.expo_push_token, d.locale
                FROM customer_push_devices d
                LEFT JOIN customer_notification_preferences p ON p.customer_id = d.customer_id
                WHERE d.customer_id = ? AND d.active = TRUE
                  AND COALESCE(p.notifications_enabled, TRUE) = TRUE
                ORDER BY d.created_at, d.id
                """, (rs, row) -> new PushDevice(rs.getObject("id", UUID.class),
                rs.getString("expo_push_token"), rs.getString("locale")), customerId);
    }

    private void record(UUID notificationId, UUID deviceId, String status, String error) {
        jdbc.update("""
                INSERT INTO notification_push_deliveries
                    (notification_id, push_device_id, status, last_error)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (notification_id, push_device_id) DO UPDATE SET
                    status = EXCLUDED.status, last_error = EXCLUDED.last_error,
                    attempts = notification_push_deliveries.attempts + 1,
                    attempted_at = now(), updated_at = now()
                """, notificationId, deviceId, status, error);
    }

    private static String safeError(RuntimeException exception) {
        String value = exception.getMessage();
        if (value == null || value.isBlank()) return "push delivery failed";
        return value.substring(0, Math.min(1000, value.length()));
    }

    private record PushDevice(UUID id, String token, String locale) { }
    private record CustomerRecipient(UUID customerId, UUID userId) { }
}
