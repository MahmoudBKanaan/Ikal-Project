package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class BlacklistRecordTest {
    @Test
    void createsActiveRecordAndPreservesArabicReasonAndActorEvidence() {
        UUID customerId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        BlacklistRecord record = new BlacklistRecord(
                customerId, "  إساءة استخدام متكررة للطلبات  ", actorId);

        assertThat(record.getCustomerId()).isEqualTo(customerId);
        assertThat(record.getReason()).isEqualTo("إساءة استخدام متكررة للطلبات");
        assertThat(record.getCreatedBy()).isEqualTo(actorId);
        assertThat(record.getCreatedAt()).isNotNull();
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.ACTIVE);
        assertThat(record.isActive()).isTrue();
        assertThat(record.belongsToCustomer(customerId)).isTrue();
    }

    @Test
    void liftsActiveRecordAndRetainsOriginalCreatorAndReason() {
        UUID creatorId = UUID.randomUUID();
        UUID resolverId = UUID.randomUUID();
        BlacklistRecord record = new BlacklistRecord(
                UUID.randomUUID(), "Repeated fraudulent claims", creatorId);

        record.lift(resolverId);

        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.LIFTED);
        assertThat(record.isActive()).isFalse();
        assertThat(record.getCreatedBy()).isEqualTo(creatorId);
        assertThat(record.getUpdatedBy()).isEqualTo(resolverId);
        assertThat(record.getReason()).isEqualTo("Repeated fraudulent claims");
        assertThatThrownBy(() -> record.lift(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("LIFTED to LIFTED");
    }

    @Test
    void validatesRequiredFieldsAndPlainTextReason() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> new BlacklistRecord(null, "reason", id))
                .isInstanceOf(NullPointerException.class).hasMessage("customerId is required");
        assertThatThrownBy(() -> new BlacklistRecord(id, "reason", null))
                .isInstanceOf(NullPointerException.class).hasMessage("createdBy is required");
        assertThatThrownBy(() -> new BlacklistRecord(id, " ", id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is required");
        assertThatThrownBy(() -> new BlacklistRecord(id, "R".repeat(2001), id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is invalid");
        assertThatThrownBy(() -> new BlacklistRecord(id, "bad\nreason", id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is invalid");
        assertThatThrownBy(() -> new BlacklistRecord(
                        id, "<script>alert('x')</script>", id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is invalid");
    }

    @Test
    void definesStableLifecycleAndSkbJpaMapping() throws Exception {
        assertThat(BlacklistStatus.values()).extracting(Enum::name)
                .containsExactly("ACTIVE", "LIFTED");
        assertThat(CustomerComment.class.getPackageName())
                .isEqualTo(BlacklistRecord.class.getPackageName());
        assertThat(BlacklistRecord.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(BlacklistRecord.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(BlacklistRecord.class.getAnnotation(Table.class).name())
                .isEqualTo("customer_blacklist_records");
        Constructor<BlacklistRecord> constructor = BlacklistRecord.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertColumn("customerId", "customer_id", false, false);
        assertColumn("reason", "reason", false, false);
        assertColumn("status", "status", false, true);
        assertThat(field("status").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return BlacklistRecord.class.getDeclaredField(name);
    }

    private static void assertColumn(
            String fieldName, String columnName, boolean nullable, boolean updatable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.updatable()).isEqualTo(updatable);
    }
}
