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
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerConsentTest {
    private static final Instant GRANTED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void recordsInitialGrantWithNormalizedEvidenceSource() {
        UUID customerId = UUID.randomUUID();
        CustomerConsent consent = new CustomerConsent(customerId,
                ConsentType.CUSTOMER_PRIVACY_NOTICE, GRANTED_AT, " mobile_app ");

        assertThat(consent.getCustomerId()).isEqualTo(customerId);
        assertThat(consent.getType()).isEqualTo(ConsentType.CUSTOMER_PRIVACY_NOTICE);
        assertThat(consent.isGranted()).isTrue();
        assertThat(consent.getGrantedAt()).isEqualTo(GRANTED_AT);
        assertThat(consent.getWithdrawnAt()).isNull();
        assertThat(consent.getSource()).isEqualTo("mobile_app");
        assertThat(consent.belongsToCustomer(customerId)).isTrue();
    }

    @Test
    void supportsWithdrawalAndLaterRegrantWithChronologicalEvidence() {
        CustomerConsent consent = consent();
        Instant withdrawnAt = GRANTED_AT.plusSeconds(60);
        Instant regrantedAt = withdrawnAt.plusSeconds(60);

        consent.withdraw(withdrawnAt, "customer_portal");
        assertThat(consent.isGranted()).isFalse();
        assertThat(consent.getGrantedAt()).isEqualTo(GRANTED_AT);
        assertThat(consent.getWithdrawnAt()).isEqualTo(withdrawnAt);
        assertThat(consent.getSource()).isEqualTo("customer_portal");

        consent.grant(regrantedAt, "mobile_app");
        assertThat(consent.isGranted()).isTrue();
        assertThat(consent.getGrantedAt()).isEqualTo(regrantedAt);
        assertThat(consent.getWithdrawnAt()).isNull();
    }

    @Test
    void rejectsOutOfOrderConsentEvidenceWithoutPartialMutation() {
        CustomerConsent consent = consent();

        assertThatThrownBy(() -> consent.withdraw(GRANTED_AT.minusSeconds(1), "WEB"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("withdrawnAt cannot be before grantedAt");
        assertThat(consent.isGranted()).isTrue();
        assertThat(consent.getSource()).isEqualTo("MOBILE_APP");

        consent.withdraw(GRANTED_AT.plusSeconds(10), "WEB");
        assertThatThrownBy(() -> consent.grant(GRANTED_AT.plusSeconds(5), "MOBILE_APP"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("grantedAt cannot be before withdrawnAt");
        assertThat(consent.isGranted()).isFalse();
        assertThat(consent.getSource()).isEqualTo("WEB");
    }

    @Test
    void validatesRequiredIdentityTypeTimestampsAndControlledSource() {
        assertThatThrownBy(() -> new CustomerConsent(
                        null, ConsentType.MARKETING, GRANTED_AT, "WEB"))
                .isInstanceOf(NullPointerException.class).hasMessage("customerId is required");
        assertThatThrownBy(() -> new CustomerConsent(
                        UUID.randomUUID(), null, GRANTED_AT, "WEB"))
                .isInstanceOf(NullPointerException.class).hasMessage("type is required");
        assertThatThrownBy(() -> new CustomerConsent(
                        UUID.randomUUID(), ConsentType.MARKETING, null, "WEB"))
                .isInstanceOf(NullPointerException.class).hasMessage("grantedAt is required");
        assertThatThrownBy(() -> new CustomerConsent(
                        UUID.randomUUID(), ConsentType.MARKETING, GRANTED_AT,
                        "<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("source is invalid");
    }

    @Test
    void definesComplianceConsentTypesAndSkbJpaMapping() throws Exception {
        assertThat(ConsentType.values()).extracting(Enum::name).containsExactly(
                "CUSTOMER_PRIVACY_NOTICE", "TERMS_AND_CONDITIONS",
                "MARKETING", "ANALYTICS_COOKIES");
        assertThat(CustomerConsent.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(CustomerConsent.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(CustomerConsent.class.getAnnotation(Table.class).name())
                .isEqualTo("customer_consents");
        Constructor<CustomerConsent> constructor = CustomerConsent.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertColumn("customerId", "customer_id", false);
        assertColumn("type", "type", false);
        assertColumn("granted", "granted", false);
        assertColumn("grantedAt", "granted_at", true);
        assertColumn("withdrawnAt", "withdrawn_at", true);
        assertColumn("source", "source", false);
        assertThat(field("type").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static CustomerConsent consent() {
        return new CustomerConsent(UUID.randomUUID(),
                ConsentType.CUSTOMER_PRIVACY_NOTICE, GRANTED_AT, "MOBILE_APP");
    }

    private static Field field(String name) throws NoSuchFieldException {
        return CustomerConsent.class.getDeclaredField(name);
    }

    private static void assertColumn(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
