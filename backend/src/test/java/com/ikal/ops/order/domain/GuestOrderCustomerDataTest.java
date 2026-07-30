package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class GuestOrderCustomerDataTest {
    @Test
    void preservesArabicGuestNameWithoutCreatingAnIdentityReference() {
        GuestOrderCustomerData data = new GuestOrderCustomerData(
                "  زائر إكال  ", " +966500000020 ", null);

        assertThat(data.fullName()).isEqualTo("زائر إكال");
        assertThat(data.phone()).isEqualTo("+966500000020");
        assertThat(data.email()).isNull();
        assertThat(data.hasEmail()).isFalse();
        assertThat(componentNames()).containsExactly("fullName", "phone", "email");
        assertThat(componentNames()).doesNotContain("customerId", "appUserId");
    }

    @Test
    void supportsAndNormalizesOptionalGuestEmail() {
        GuestOrderCustomerData data = new GuestOrderCustomerData(
                "Guest Customer", "+966500000020", " GUEST@EXAMPLE.COM ");

        assertThat(data.email()).isEqualTo("guest@example.com");
        assertThat(data.hasEmail()).isTrue();
    }

    @Test
    void requiresGuestNameAndPhone() {
        assertThatThrownBy(() -> new GuestOrderCustomerData(
                        null, "+966500000020", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("fullName is required for a guest order");
        assertThatThrownBy(() -> new GuestOrderCustomerData(
                        "Guest", " ", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("phone is required for a guest order");
    }

    @Test
    void rejectsOversizedControlCharacterAndExecutableValues() {
        assertThatThrownBy(() -> new GuestOrderCustomerData(
                        "N".repeat(256), "+966500000020", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("fullName is invalid");
        assertThatThrownBy(() -> new GuestOrderCustomerData(
                        "Guest", "1".repeat(51), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("phone is invalid");
        assertThatThrownBy(() -> new GuestOrderCustomerData(
                        "Guest\nName", "+966500000020", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("fullName is invalid");
        assertThatThrownBy(() -> new GuestOrderCustomerData(
                        "<script>alert(1)</script>", "+966500000020", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("fullName is invalid");
        assertThatThrownBy(() -> new GuestOrderCustomerData(
                        "Guest", "+966500000020", "not-an-email"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("email is invalid");
    }

    private static String[] componentNames() {
        return Arrays.stream(GuestOrderCustomerData.class.getRecordComponents())
                .map(RecordComponent::getName)
                .toArray(String[]::new);
    }
}
