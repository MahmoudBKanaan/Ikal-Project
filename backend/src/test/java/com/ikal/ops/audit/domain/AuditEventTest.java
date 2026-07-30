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

class AuditEventTest {

    @Test
    void createsAuditEventFromKnowledgeBaseConstructor() {
        UUID ikalCompanyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();

        AuditEvent event = new AuditEvent(
                ikalCompanyId,
                legalEntityId,
                brandId,
                actorUserId,
                " orders.order.create ",
                " order ",
                resourceId);

        assertThat(event.getIkalCompanyId()).isEqualTo(ikalCompanyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getBrandId()).isEqualTo(brandId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("orders.order.create");
        assertThat(event.getResourceType()).isEqualTo("order");
        assertThat(event.getResourceId()).isEqualTo(resourceId);
        assertThat(event.getId()).isNull();
        assertThat(event.getCreatedAt()).isNull();
    }

    @Test
    void requiresNonBlankAction() {
        assertThatThrownBy(() -> new AuditEvent(null, null, null, null, "order", UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("action is required");
        assertThatThrownBy(() -> new AuditEvent(null, null, null, " ", "order", UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("action is required");
    }

    @Test
    void attachesRequestMetadataAndDetails() {
        UUID requestId = UUID.randomUUID();
        AuditEvent event = new AuditEvent(null, null, null, "security.permission.denied", null, null);

        event.attachRequest(" 10.0.0.15 ", " Ikal App/1.0 ", requestId);
        event.attachDetails(" {\"permission\":\"security.user.manage\"} ");

        assertThat(event.getIpAddress()).isEqualTo("10.0.0.15");
        assertThat(event.getUserAgent()).isEqualTo("Ikal App/1.0");
        assertThat(event.getRequestId()).isEqualTo(requestId);
        assertThat(event.getDetailsJson()).isEqualTo("{\"permission\":\"security.user.manage\"}");
    }

    @Test
    void treatsBlankOptionalTextAsAbsent() {
        AuditEvent event = new AuditEvent(null, null, null, "security.permission.denied", " ", null);

        event.attachRequest(" ", " ", null);
        event.attachDetails(" ");

        assertThat(event.getResourceType()).isNull();
        assertThat(event.getIpAddress()).isNull();
        assertThat(event.getUserAgent()).isNull();
        assertThat(event.getRequestId()).isNull();
        assertThat(event.getDetailsJson()).isNull();
    }

    @Test
    void setsCreatedAtWhenPersisted() {
        AuditEvent event = new AuditEvent(null, null, null, "orders.order.read", "order", UUID.randomUUID());

        event.prePersist();

        assertThat(event.getCreatedAt()).isBetween(Instant.now().minusSeconds(5), Instant.now().plusSeconds(1));
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(AuditEvent.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(AuditEvent.class.getAnnotation(Table.class).name()).isEqualTo("audit_events");

        Constructor<AuditEvent> constructor = AuditEvent.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        Field id = field("id");
        assertThat(id.getAnnotation(Id.class)).isNotNull();
        assertThat(id.getAnnotation(GeneratedValue.class).strategy()).isEqualTo(GenerationType.UUID);

        assertField("id", "id", false, false);
        assertField("ikalCompanyId", "ikal_company_id", true, false);
        assertField("legalEntityId", "legal_entity_id", true, false);
        assertField("brandId", "brand_id", true, false);
        assertField("actorUserId", "actor_user_id", true, false);
        assertField("action", "action", false, false);
        assertField("resourceType", "resource_type", true, false);
        assertField("resourceId", "resource_id", true, false);
        assertField("ipAddress", "ip_address", true, false);
        assertField("userAgent", "user_agent", true, false);
        assertField("requestId", "request_id", true, false);
        assertField("detailsJson", "details_json", true, false);
        assertField("createdAt", "created_at", false, false);

        assertThat(field("action").getAnnotation(Column.class).length()).isEqualTo(180);
        assertThat(field("resourceType").getAnnotation(Column.class).length()).isEqualTo(180);
        assertThat(field("ipAddress").getAnnotation(Column.class).length()).isEqualTo(80);
        assertThat(field("detailsJson").getAnnotation(Column.class).columnDefinition()).isEqualTo("jsonb");
        assertThat(field("detailsJson").getAnnotation(JdbcTypeCode.class).value()).isEqualTo(SqlTypes.JSON);

        Method prePersist = AuditEvent.class.getDeclaredMethod("prePersist");
        assertThat(prePersist.getAnnotation(PrePersist.class)).isNotNull();
        assertThat(Modifier.isProtected(prePersist.getModifiers())).isTrue();
    }

    private static Field field(String name) throws NoSuchFieldException {
        return AuditEvent.class.getDeclaredField(name);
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
