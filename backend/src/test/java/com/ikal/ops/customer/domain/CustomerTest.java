package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.IkalScopedEntity;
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
class CustomerTest {

    @Test
    void maintainsArabicNameSearchKeyWithoutChangingDisplayName() {
        Customer customer = new Customer(UUID.randomUUID(), null,
                "أَحــمد العُتَيبي", "+966500000000", null);

        assertThat(customer.getFullName()).isEqualTo("أَحــمد العُتَيبي");
        assertThat(customer.getNormalizedSearchText()).isEqualTo("احمد العتيبي");

        customer.updateProfile("إِبــراهيم", "+966500000000", null);
        assertThat(customer.getFullName()).isEqualTo("إِبــراهيم");
        assertThat(customer.getNormalizedSearchText()).isEqualTo("ابراهيم");
    }

    @Test
    void newRegisteredCustomerStartsPendingVerificationAndLinksToAppUser() {
        UUID companyId = UUID.randomUUID();
        UUID appUserId = UUID.randomUUID();

        Customer customer = new Customer(
                companyId, appUserId, "Customer Name", "+966500000000", "customer@example.com");

        assertThat(customer.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(customer.getAppUserId()).isEqualTo(appUserId);
        assertThat(customer.getFullName()).isEqualTo("Customer Name");
        assertThat(customer.getPhone()).isEqualTo("+966500000000");
        assertThat(customer.getEmail()).isEqualTo("customer@example.com");
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.PENDING_VERIFICATION);
    }

    @Test
    void storesCompleteArabicAndEnglishCustomerName() {
        String fullName = "عبد الرحمن بن محمد Al-Qahtani";

        Customer customer = new Customer(
                UUID.randomUUID(), null, fullName, "+966500000024", null);

        assertThat(customer.getFullName()).isEqualTo(fullName);
    }

    @Test
    void acceptsArabicNamePunctuationNumeralsAndMixedText() {
        String fullName = "د. سارة العتيبي ١٢٣ - Sara Al-Otaibi";

        Customer customer = new Customer(
                UUID.randomUUID(), null, "  " + fullName + "  ", "+966500000024", null);

        assertThat(customer.getFullName()).isEqualTo(fullName);
    }

    @Test
    void measuresCustomerNameLimitByUnicodeCodePoint() {
        String supplementaryCharacter = new String(Character.toChars(0x1F600));
        String nameAtLimit = supplementaryCharacter.repeat(255);

        Customer customer = new Customer(
                UUID.randomUUID(), null, nameAtLimit, "+966500000024", null);

        assertThat(customer.getFullName().codePointCount(0, customer.getFullName().length()))
                .isEqualTo(255);
        assertThatThrownBy(() -> new Customer(
                        UUID.randomUUID(), null, supplementaryCharacter.repeat(256),
                        "+966500000024", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("fullName is invalid");
    }

    @Test
    void storesCustomerPhoneWithoutLosingSaudiCountryCode() {
        Customer customer = new Customer(
                UUID.randomUUID(), null, "Customer", "+966 50 123 4567", null);

        assertThat(customer.getPhone()).isEqualTo("+966 50 123 4567");
    }

    @Test
    void storesNormalizedEmailOrNullWhenCustomerDoesNotProvideOne() {
        Customer withEmail = new Customer(
                UUID.randomUUID(), null, "Customer", "+966500000025", " USER@EXAMPLE.COM ");
        Customer withoutEmail = new Customer(
                UUID.randomUUID(), null, "Guest", "+966500000026", "   ");

        assertThat(withEmail.getEmail()).isEqualTo("user@example.com");
        assertThat(withoutEmail.getEmail()).isNull();
    }

    @Test
    void supportsGuestCustomerThenOneTimeIdentityAttachment() {
        Customer customer = new Customer(
                UUID.randomUUID(), null, "زائر إكال", "+966500000001", null);
        UUID appUserId = UUID.randomUUID();

        assertThat(customer.hasAppUser()).isFalse();
        customer.attachAppUser(appUserId);
        customer.attachAppUser(appUserId);

        assertThat(customer.hasAppUser()).isTrue();
        assertThat(customer.getAppUserId()).isEqualTo(appUserId);
        assertThatThrownBy(() -> customer.attachAppUser(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("customer is already linked to an app user");
    }

    @Test
    void rejectsNullIdentityAttachmentWithoutChangingGuestCustomer() {
        Customer customer = new Customer(
                UUID.randomUUID(), null, "Guest Customer", "+966500000001", null);

        assertThatThrownBy(() -> customer.attachAppUser(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("appUserId is required");
        assertThat(customer.getAppUserId()).isNull();
        assertThat(customer.hasAppUser()).isFalse();
    }

    @Test
    void customerProfileSupportsVerificationAndAccountLifecycle() {
        Customer customer = new Customer(
                UUID.randomUUID(), UUID.randomUUID(), "Customer", "+966500000000", null);

        customer.activate();
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
        assertThat(customer.isActive()).isTrue();
        customer.deactivate();
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.INACTIVE);
        customer.block();
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.BLOCKED);
        assertThat(customer.isBlocked()).isTrue();
        assertThatThrownBy(customer::activate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Customer cannot transition from BLOCKED to ACTIVE");
        assertThatThrownBy(customer::deactivate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("blocked customer must be explicitly unblocked");
        customer.unblock();
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.INACTIVE);
        customer.activate();
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
    }

    @Test
    void rejectsUnblockForCustomerThatIsNotBlocked() {
        Customer customer = new Customer(
                UUID.randomUUID(), null, "Customer", "+966500000031", null);

        assertThatThrownBy(customer::unblock)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("only a blocked customer can be unblocked");
    }

    @Test
    void requiresCustomerNameAndPhone() {
        assertThatThrownBy(() -> new Customer(
                        UUID.randomUUID(), UUID.randomUUID(), " ", "+966500000000", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Customer(
                        UUID.randomUUID(), UUID.randomUUID(), "Customer", " ", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updatesProfileAtomicallyAndNormalizesOptionalEmail() {
        Customer customer = new Customer(
                UUID.randomUUID(), null, "Old Name", "+966500000000", " OLD@EXAMPLE.COM ");

        customer.updateProfile("  اسم العميل  ", " +966511111111 ", " NEW@EXAMPLE.COM ");

        assertThat(customer.getFullName()).isEqualTo("اسم العميل");
        assertThat(customer.getPhone()).isEqualTo("+966511111111");
        assertThat(customer.getEmail()).isEqualTo("new@example.com");

        assertThatThrownBy(() -> customer.updateProfile(
                        "Partially changed", "+966522222222", "not-an-email"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("email is invalid");
        assertThat(customer.getFullName()).isEqualTo("اسم العميل");
        assertThat(customer.getPhone()).isEqualTo("+966511111111");
    }

    @Test
    void rejectsOversizedControlCharacterAndExecutableProfileValues() {
        assertThatThrownBy(() -> new Customer(UUID.randomUUID(), null,
                        "N".repeat(256), "+966500000000", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("fullName is invalid");
        assertThatThrownBy(() -> new Customer(UUID.randomUUID(), null,
                        "Name", "1".repeat(51), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("phone is invalid");
        assertThatThrownBy(() -> new Customer(UUID.randomUUID(), null,
                        "<script>alert(1)</script>", "+966500000000", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("fullName is invalid");
        assertThatThrownBy(() -> new Customer(UUID.randomUUID(), null,
                        "Name", "+966500000000", "bad\n@example.com"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("email is invalid");
    }

    @Test
    void definesExactStatusValuesAndSkbJpaMapping() throws Exception {
        assertThat(CustomerStatus.values()).extracting(Enum::name).containsExactly(
                "PENDING_VERIFICATION", "ACTIVE", "INACTIVE", "BLOCKED");
        assertThat(Customer.class.getSuperclass()).isEqualTo(IkalScopedEntity.class);
        assertThat(Customer.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Customer.class.getAnnotation(Table.class).name()).isEqualTo("customers");
        Constructor<Customer> constructor = Customer.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("appUserId", "app_user_id", true, true);
        assertField("fullName", "full_name", false, false);
        assertField("phone", "phone", false, false);
        Column normalizedPhone = field("normalizedPhoneSearchText").getAnnotation(Column.class);
        assertThat(normalizedPhone.name()).isEqualTo("normalized_phone_search_text");
        assertThat(normalizedPhone.insertable()).isFalse();
        assertThat(normalizedPhone.updatable()).isFalse();
        assertField("email", "email", true, false);
        assertField("status", "status", false, false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Customer.class.getDeclaredField(name);
    }

    private static void assertField(
            String fieldName, String columnName, boolean nullable, boolean unique)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.unique()).isEqualTo(unique);
    }
}
