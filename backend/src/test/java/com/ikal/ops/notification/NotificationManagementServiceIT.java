package com.ikal.ops.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.notification.domain.*;
import com.ikal.ops.notification.dto.NotificationManagementDtos.SendRequest;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.CreateRequest;
import com.ikal.ops.notification.service.NotificationManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.util.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://127.0.0.1:5433/ikal_ops_dev}",
        "spring.datasource.username=${TEST_DB_USER:ikal}",
        "spring.datasource.password=${TEST_DB_PASSWORD:ikal_dev_password}",
        "spring.data.redis.host=${REDIS_HOST:127.0.0.1}",
        "spring.data.redis.port=${REDIS_PORT:6380}",
        "ikal.object-storage.enabled=true",
        "ikal.object-storage.endpoint=http://127.0.0.1:10000",
        "ikal.object-storage.internal-endpoint=http://127.0.0.1:10000",
        "ikal.object-storage.access-key=ikal_dev_minio",
        "ikal.object-storage.secret-key=ikal_dev_minio_password",
        "ikal.object-storage.bucket=ikal-dev",
        "ikal.object-storage.region=local"
})
@Transactional
class NotificationManagementServiceIT {
    @Autowired NotificationManagementService notifications;
    @Autowired JdbcTemplate jdbc;

    @Test
    void sendPersistsNotificationAttemptAndLocalInboxAndReplaysIdempotently() {
        UserScope scope = jdbc.query("""
                SELECT id, ikal_company_id FROM app_users
                WHERE deleted_at IS NULL ORDER BY created_at, id LIMIT 1
                """, rs -> {
            if (!rs.next()) throw new IllegalStateException("dev seed requires an app user");
            return new UserScope(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class));
        });
        CurrentUser actor = new CurrentUser(scope.userId(), scope.companyId(), "notification-it",
                Set.of("notification.send", "notification.template.manage"),
                Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, scope.companyId())));
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        var template = notifications.createTemplate(new CreateRequest("IT_NOTICE_" + suffix,
                "Delivery notice", "إشعار توصيل", "Delivery accepted", "تم قبول التوصيل",
                NotificationChannel.IN_APP), "it-template-" + suffix, actor);

        SendRequest request = new SendRequest(template.id(), scope.userId(),
                NotificationType.SYSTEM, "ar", Map.of());
        String sendKey = "it-send-" + suffix;
        var sent = notifications.send(request, sendKey, actor);
        var replay = notifications.send(request, sendKey, actor);

        assertThat(sent.status()).isEqualTo(NotificationDispatchStatus.SENT);
        assertThat(sent.attemptCount()).isEqualTo(1);
        assertThat(replay.id()).isEqualTo(sent.id());
        assertThat(notifications.deliveries(sent.id(), PaginationRequest.defaults(), actor).content()).singleElement()
                .satisfies(attempt -> assertThat(attempt.status())
                        .isEqualTo(NotificationDeliveryStatus.SENT));
        Integer localRows = jdbc.queryForObject(
                "SELECT count(*) FROM notification_local_inbox WHERE notification_id = ?",
                Integer.class, sent.inboxNotificationId());
        assertThat(localRows).isEqualTo(1);
        Integer outboxRows = jdbc.queryForObject(
                "SELECT count(*) FROM outbox_events WHERE aggregate_type = 'Notification' AND aggregate_id = ?",
                Integer.class, sent.id());
        assertThat(outboxRows).isEqualTo(1);
    }

    private record UserScope(UUID userId, UUID companyId) {}
}
