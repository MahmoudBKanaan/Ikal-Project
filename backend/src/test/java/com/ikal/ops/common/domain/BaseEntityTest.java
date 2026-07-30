package com.ikal.ops.common.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BaseEntityTest {

    @Test
    void markCreatedSetsCreationAndUpdateAuditFields() {
        TestEntity entity = new TestEntity();
        UUID userId = UUID.randomUUID();

        entity.markCreated(userId);

        assertThat(entity.createdAt).isNotNull();
        assertThat(entity.updatedAt).isNotNull();
        assertThat(entity.createdBy).isEqualTo(userId);
        assertThat(entity.updatedBy).isEqualTo(userId);
        assertThat(entity.updatedAt).isAfterOrEqualTo(entity.createdAt);
    }

    @Test
    void markUpdatedChangesUpdateAuditFieldsOnly() {
        TestEntity entity = new TestEntity();
        UUID creatorId = UUID.randomUUID();
        UUID updaterId = UUID.randomUUID();
        entity.markCreated(creatorId);
        Instant createdAt = entity.createdAt;

        entity.markUpdated(updaterId);

        assertThat(entity.createdAt).isEqualTo(createdAt);
        assertThat(entity.createdBy).isEqualTo(creatorId);
        assertThat(entity.updatedBy).isEqualTo(updaterId);
        assertThat(entity.updatedAt).isAfterOrEqualTo(createdAt);
    }

    @Test
    void markDeletedMarksEntityAsDeleted() {
        TestEntity entity = new TestEntity();
        UUID deleterId = UUID.randomUUID();

        entity.markDeleted(deleterId);

        assertThat(entity.isDeleted()).isTrue();
        assertThat(entity.deletedAt).isNotNull();
        assertThat(entity.deletedBy).isEqualTo(deleterId);
        assertThat(entity.updatedBy).isEqualTo(deleterId);
        assertThat(entity.updatedAt).isNotNull();
    }

    @Test
    void restoreClearsDeleteAuditFieldsAndMarksUpdated() {
        TestEntity entity = new TestEntity();
        UUID deleterId = UUID.randomUUID();
        UUID restorerId = UUID.randomUUID();
        entity.markDeleted(deleterId);

        entity.restore(restorerId);

        assertThat(entity.isDeleted()).isFalse();
        assertThat(entity.deletedAt).isNull();
        assertThat(entity.deletedBy).isNull();
        assertThat(entity.updatedBy).isEqualTo(restorerId);
        assertThat(entity.updatedAt).isNotNull();
    }

    @Test
    void prePersistSetsAuditTimestampsWhenMissing() {
        TestEntity entity = new TestEntity();

        entity.invokePrePersist();

        assertThat(entity.getCreatedAt()).isNotNull();
        assertThat(entity.getUpdatedAt()).isEqualTo(entity.getCreatedAt());
    }

    @Test
    void prePersistDoesNotOverwriteExplicitCreationTimestamp() {
        TestEntity entity = new TestEntity();
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        entity.createdAt = createdAt;

        entity.invokePrePersist();

        assertThat(entity.getCreatedAt()).isEqualTo(createdAt);
        assertThat(entity.getUpdatedAt()).isEqualTo(createdAt);
    }

    @Test
    void preUpdateRefreshesUpdatedTimestampOnly() {
        TestEntity entity = new TestEntity();
        entity.createdAt = Instant.parse("2026-01-01T00:00:00Z");
        entity.updatedAt = entity.createdAt;

        entity.invokePreUpdate();

        assertThat(entity.getCreatedAt()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(entity.getUpdatedAt()).isAfter(entity.getCreatedAt());
    }

    @Test
    void baseEntityUsesKnowledgeBaseJpaMappingConventions() throws NoSuchFieldException, NoSuchMethodException {
        assertThat(BaseEntity.class.getAnnotation(MappedSuperclass.class)).isNotNull();
        assertField("id", "id", false, false);
        assertThat(field("id").getAnnotation(Id.class)).isNotNull();
        assertThat(field("id").getAnnotation(GeneratedValue.class).strategy()).isEqualTo(GenerationType.UUID);
        assertField("createdAt", "created_at", false, false);
        assertField("createdBy", "created_by", true, false);
        assertField("updatedAt", "updated_at", false, true);
        assertField("updatedBy", "updated_by", true, true);
        assertField("deletedAt", "deleted_at", true, true);
        assertField("deletedBy", "deleted_by", true, true);
        assertField("version", "version", false, true);
        assertThat(field("version").getAnnotation(Version.class)).isNotNull();
        assertThat(method("prePersist").getAnnotation(PrePersist.class)).isNotNull();
        assertThat(method("preUpdate").getAnnotation(PreUpdate.class)).isNotNull();
    }

    private static final class TestEntity extends BaseEntity {

        void invokePrePersist() {
            prePersist();
        }

        void invokePreUpdate() {
            preUpdate();
        }
    }

    private static Field field(String name) throws NoSuchFieldException {
        return BaseEntity.class.getDeclaredField(name);
    }

    private static Method method(String name) throws NoSuchMethodException {
        return BaseEntity.class.getDeclaredMethod(name);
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
