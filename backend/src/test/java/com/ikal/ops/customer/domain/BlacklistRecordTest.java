package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.security.ScopeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class BlacklistRecordTest {
    private static final Instant NOW = Instant.parse("2026-08-23T12:00:00Z");

    @Test
    void createsDraftCaseWithExactScopeEvidenceAndArabicReason() {
        UUID customerId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        BlacklistRecord record = draft(
                customerId, ScopeType.BRAND, brandId, "  إساءة استخدام متكررة للطلبات  ", actorId);

        assertThat(record.getCustomerId()).isEqualTo(customerId);
        assertThat(record.getCaseName()).isEqualTo("Repeated order abuse case");
        assertThat(record.getScopeType()).isEqualTo(ScopeType.BRAND);
        assertThat(record.getScopeId()).isEqualTo(brandId);
        assertThat(record.getReason()).isEqualTo("إساءة استخدام متكررة للطلبات");
        assertThat(record.getEvidence()).isEqualTo("Captured checkout replay");
        assertThat(record.getCreatedBy()).isEqualTo(actorId);
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.DRAFT);
        assertThat(record.isActive()).isFalse();
        assertThat(record.belongsToCustomer(customerId)).isTrue();
    }

    @Test
    void activateExpireAndRestoreFollowAuditedLifecycle() {
        UUID reviewerId = UUID.randomUUID();
        BlacklistRecord record = draft(
                UUID.randomUUID(), ScopeType.IKAL_COMPANY, UUID.randomUUID(),
                "Repeated fraudulent claims", UUID.randomUUID());

        record.activate(reviewerId, NOW);
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.ACTIVE);
        assertThat(record.getReviewerId()).isEqualTo(reviewerId);
        assertThat(record.getStartsAt()).isEqualTo(NOW);

        record.expire(reviewerId, NOW.plusSeconds(60));
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.EXPIRED);
        assertThat(record.getEndsAt()).isEqualTo(NOW.plusSeconds(60));

        record.restore(reviewerId);
        assertThat(record.getStatus()).isEqualTo(BlacklistStatus.LIFTED);
        assertThat(record.isActive()).isFalse();
        assertThatThrownBy(() -> record.restore(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("LIFTED to LIFTED");
    }

    @Test
    void restrictsOrderingOnlyForMatchingExactScopeWhileActive() {
        UUID companyId = UUID.randomUUID();
        UUID brandA = UUID.randomUUID();
        UUID brandB = UUID.randomUUID();
        UUID channel = UUID.randomUUID();
        BlacklistRecord record = draft(
                UUID.randomUUID(), ScopeType.BRAND, brandA, "Abuse", UUID.randomUUID());
        record.activate(UUID.randomUUID(), NOW);
        BlacklistOrderContext brandAOrder = new BlacklistOrderContext(
                companyId, null, brandA, null, null, channel);
        BlacklistOrderContext brandBOrder = new BlacklistOrderContext(
                companyId, null, brandB, null, null, channel);

        assertThat(record.restrictsOrderingAt(brandAOrder, NOW)).isTrue();
        assertThat(record.restrictsOrderingAt(brandBOrder, NOW)).isFalse();

        record.restore(UUID.randomUUID());
        assertThat(record.restrictsOrderingAt(brandAOrder, NOW)).isFalse();
    }

    @Test
    void companyScopeDoesNotInheritToUnrelatedDimensionsAndOutletStaysExact() {
        UUID companyId = UUID.randomUUID();
        UUID otherCompany = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletA = UUID.randomUUID();
        UUID outletB = UUID.randomUUID();
        UUID channel = UUID.randomUUID();
        BlacklistRecord companyCase = draft(
                UUID.randomUUID(), ScopeType.IKAL_COMPANY, companyId, "Fraud", UUID.randomUUID());
        companyCase.activate(UUID.randomUUID(), NOW);
        BlacklistRecord outletCase = draft(
                UUID.randomUUID(), ScopeType.OUTLET, outletA, "Abuse", UUID.randomUUID());
        outletCase.activate(UUID.randomUUID(), NOW);

        BlacklistOrderContext inCompany = new BlacklistOrderContext(
                companyId, null, brandId, outletB, null, channel);
        BlacklistOrderContext otherCompanyOrder = new BlacklistOrderContext(
                otherCompany, null, brandId, outletA, null, channel);
        BlacklistOrderContext outletAOrder = new BlacklistOrderContext(
                companyId, null, brandId, outletA, null, channel);

        assertThat(companyCase.restrictsOrderingAt(inCompany, NOW)).isTrue();
        assertThat(companyCase.restrictsOrderingAt(otherCompanyOrder, NOW)).isFalse();
        assertThat(outletCase.restrictsOrderingAt(outletAOrder, NOW)).isTrue();
        assertThat(outletCase.restrictsOrderingAt(inCompany, NOW)).isFalse();
    }

    @Test
    void validatesRequiredFieldsAndPlainTextReason() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> draft(null, ScopeType.BRAND, id, "reason", id))
                .isInstanceOf(NullPointerException.class).hasMessage("customerId is required");
        assertThatThrownBy(() -> draft(id, ScopeType.BRAND, id, "reason", null))
                .isInstanceOf(NullPointerException.class).hasMessage("createdBy is required");
        assertThatThrownBy(() -> draft(id, ScopeType.BRAND, id, " ", id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is required");
        assertThatThrownBy(() -> draft(id, ScopeType.BRAND, id, "R".repeat(2001), id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is invalid");
        assertThatThrownBy(() -> draft(id, ScopeType.BRAND, id, "bad\nreason", id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is invalid");
        assertThatThrownBy(() -> draft(id, ScopeType.SELF, id, "reason", id))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("scopeType is invalid");
    }

    @Test
    void definesStableLifecycleAndJpaMapping() throws Exception {
        assertThat(BlacklistStatus.values()).extracting(Enum::name)
                .containsExactly("DRAFT", "ACTIVE", "EXPIRED", "LIFTED");
        assertThat(BlacklistRecord.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(BlacklistRecord.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(BlacklistRecord.class.getAnnotation(Table.class).name())
                .isEqualTo("customer_blacklist_records");
        Constructor<BlacklistRecord> constructor = BlacklistRecord.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertColumn("customerId", "customer_id", false, false);
        assertColumn("caseName", "case_name", false, true);
        assertColumn("reason", "reason", false, true);
        assertColumn("status", "status", false, true);
        assertThat(field("status").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
    }

    private static BlacklistRecord draft(
            UUID customerId, ScopeType scopeType, UUID scopeId, String reason, UUID createdBy) {
        return new BlacklistRecord(
                customerId,
                "Repeated order abuse case",
                scopeType,
                scopeId,
                BlacklistReasonCode.FRAUD,
                reason,
                "Captured checkout replay",
                null,
                null,
                createdBy);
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
