package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageCreatedAtTest {

    @Test
    void creationMetadataSetsCreatedAtAndActor() {
        ContactMessage message = contactMessage();
        UUID actorId = UUID.randomUUID();
        Instant before = Instant.now();

        message.markCreated(actorId);

        assertThat(message.getCreatedAt()).isBetween(before, Instant.now());
        assertThat(message.getCreatedBy()).isEqualTo(actorId);
        assertThat(message.getUpdatedAt()).isEqualTo(message.getCreatedAt());
        assertThat(message.getUpdatedBy()).isEqualTo(actorId);
    }

    @Test
    void laterUpdatesDoNotReplaceCreatedAt() {
        ContactMessage message = contactMessage();
        message.markCreated(UUID.randomUUID());
        Instant createdAt = message.getCreatedAt();

        message.markUpdated(UUID.randomUUID());

        assertThat(message.getCreatedAt()).isEqualTo(createdAt);
        assertThat(message.getUpdatedAt()).isAfterOrEqualTo(createdAt);
    }

    @Test
    void inheritedCreatedAtMappingIsRequiredAndNotUpdatable() throws NoSuchFieldException {
        Field field = BaseEntity.class.getDeclaredField("createdAt");
        Column column = field.getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("created_at");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void contactMessageSchemaProvidesCreatedAtDefault() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V137__create_contact_messages.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("created_at TIMESTAMPTZ NOT NULL DEFAULT now()");
    }

    private static ContactMessage contactMessage() {
        return new ContactMessage(
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                "Ahmed", null, "+966501234567", null, "Please contact me",
                "/contact", null, Instant.parse("2026-07-15T08:00:00Z"));
    }
}
