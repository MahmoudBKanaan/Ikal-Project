package com.ikal.ops.audit.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.junit.jupiter.api.Test;

class SecurityEventTest {

    @Test
    void createsSecurityEventFromKnowledgeBaseConstructor() {
        UUID ikalCompanyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();

        SecurityEvent event = new SecurityEvent(
                ikalCompanyId,
                actorUserId,
                " auth.login.failed ",
                " high ");

        assertThat(event.getIkalCompanyId()).isEqualTo(ikalCompanyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getEventType()).isEqualTo("auth.login.failed");
        assertThat(event.getRiskLevel()).isEqualTo("high");
        assertThat(event.getId()).isNull();
        assertThat(event.getCreatedAt()).isNull();
        assertThat(event.getResolvedAt()).isNull();
        assertThat(event.getResolvedBy()).isNull();
    }

    @Test
    void requiresCompanyEventTypeAndRiskLevel() {
        assertThatThrownBy(() -> new SecurityEvent(null, null, "auth.login.failed", "high"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new SecurityEvent(UUID.randomUUID(), null, " ", "high"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("eventType is required");
        assertThatThrownBy(() -> new SecurityEvent(UUID.randomUUID(), null, "auth.login.failed", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("riskLevel is required");
    }

    @Test
    void attachesRequestMetadata() {
        UUID requestId = UUID.randomUUID();
        SecurityEvent event = new SecurityEvent(UUID.randomUUID(), null, "auth.login.failed", "medium");

        event.attachRequest(" 10.0.0.22 ", " Ikal Admin/1.0 ", requestId);

        assertThat(event.getIpAddress()).isEqualTo("10.0.0.22");
        assertThat(event.getUserAgent()).isEqualTo("Ikal Admin/1.0");
        assertThat(event.getRequestId()).isEqualTo(requestId);
    }

    @Test
    void treatsBlankRequestTextAsAbsent() {
        SecurityEvent event = new SecurityEvent(UUID.randomUUID(), null, "auth.login.failed", "medium");

        event.attachRequest(" ", " ", null);

        assertThat(event.getIpAddress()).isNull();
        assertThat(event.getUserAgent()).isNull();
        assertThat(event.getRequestId()).isNull();
    }

    @Test
    void masksSensitiveSecurityEventDetails() {
        SecurityEvent event = new SecurityEvent(UUID.randomUUID(), null, "auth.login.failed", "high");

        event.attachDetails(
                "{\"email\":\"person@example.test\",\"otp\":\"123456\",\"attemptCount\":5}");

        assertThat(event.getDetailsJson())
                .contains("\"email\":\"[REDACTED]\"")
                .contains("\"otp\":\"[REDACTED]\"")
                .contains("\"attemptCount\":5")
                .doesNotContain("person@example.test", "123456");
    }

    @Test
    void marksEventResolved() {
        UUID resolvedBy = UUID.randomUUID();
        SecurityEvent event = new SecurityEvent(UUID.randomUUID(), null, "auth.login.failed", "high");

        event.markResolved(resolvedBy, "Reviewed and contained");

        assertThat(event.getResolvedBy()).isEqualTo(resolvedBy);
        assertThat(event.getResolvedAt()).isBetween(Instant.now().minusSeconds(5), Instant.now().plusSeconds(1));
    }

    @Test
    void requiresResolvedByWhenResolving() {
        SecurityEvent event = new SecurityEvent(UUID.randomUUID(), null, "auth.login.failed", "high");

        assertThatThrownBy(() -> event.markResolved(null, "Reviewed"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("resolvedBy is required");
    }

    @Test
    void rejectsRepeatedResolution() {
        SecurityEvent event = new SecurityEvent(UUID.randomUUID(), null, "auth.login.failed", "high");
        event.markResolved(UUID.randomUUID(), "Reviewed once");

        assertThatThrownBy(() -> event.markResolved(UUID.randomUUID(), "Reviewed twice"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Security event is already resolved");
        assertThat(event.isResolved()).isTrue();
    }

    @Test
    void setsCreatedAtWhenPersisted() {
        SecurityEvent event = new SecurityEvent(UUID.randomUUID(), null, "auth.login.failed", "high");

        event.prePersist();

        assertThat(event.getCreatedAt()).isBetween(Instant.now().minusSeconds(5), Instant.now().plusSeconds(1));
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(SecurityEvent.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(SecurityEvent.class.getAnnotation(Table.class).name()).isEqualTo("security_events");

        Constructor<SecurityEvent> constructor = SecurityEvent.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        Field id = field("id");
        assertThat(id.getAnnotation(Id.class)).isNotNull();
        assertThat(id.getAnnotation(GeneratedValue.class).strategy()).isEqualTo(GenerationType.UUID);

        assertField("id", "id", false, false);
        assertField("ikalCompanyId", "ikal_company_id", false, false);
        assertField("actorUserId", "actor_user_id", true, false);
        assertField("eventType", "event_type", false, false);
        assertField("riskLevel", "risk_level", false, false);
        assertField("ipAddress", "ip_address", true, false);
        assertField("userAgent", "user_agent", true, false);
        assertField("requestId", "request_id", true, false);
        assertField("detailsJson", "details_json", true, false);
        assertField("createdAt", "created_at", false, false);
        assertField("resolvedAt", "resolved_at", true, true);
        assertField("resolvedBy", "resolved_by", true, true);

        assertThat(field("eventType").getAnnotation(Column.class).length()).isEqualTo(180);
        assertThat(field("riskLevel").getAnnotation(Column.class).length()).isEqualTo(50);
        assertThat(field("ipAddress").getAnnotation(Column.class).length()).isEqualTo(80);
        assertThat(field("detailsJson").getAnnotation(Column.class).columnDefinition()).isEqualTo("jsonb");
        assertThat(field("detailsJson").getAnnotation(JdbcTypeCode.class).value()).isEqualTo(SqlTypes.JSON);

        Method prePersist = SecurityEvent.class.getDeclaredMethod("prePersist");
        assertThat(prePersist.getAnnotation(PrePersist.class)).isNotNull();
        assertThat(Modifier.isProtected(prePersist.getModifiers())).isTrue();
    }

    private static Field field(String name) throws NoSuchFieldException {
        return SecurityEvent.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable, boolean updatable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.updatable()).isEqualTo(updatable);
    }
}
