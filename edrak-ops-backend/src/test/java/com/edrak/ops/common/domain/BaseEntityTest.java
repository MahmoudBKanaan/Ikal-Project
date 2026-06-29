package com.edrak.ops.common.domain;

import static org.assertj.core.api.Assertions.assertThat;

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

    private static final class TestEntity extends BaseEntity {
    }
}
