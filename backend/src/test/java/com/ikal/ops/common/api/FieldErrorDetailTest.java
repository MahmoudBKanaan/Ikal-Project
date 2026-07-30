package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class FieldErrorDetailTest {

    @Test
    void createsStructuredFieldValidationError() {
        FieldErrorDetail detail = new FieldErrorDetail(
                "nameEn",
                "NotBlank",
                "English name is required",
                "");

        assertThat(detail.field()).isEqualTo("nameEn");
        assertThat(detail.code()).isEqualTo("NotBlank");
        assertThat(detail.message()).isEqualTo("English name is required");
        assertThat(detail.rejectedValue()).isEqualTo("");
        assertThat(detail.hasRejectedValue()).isTrue();
    }

    @Test
    void supportsFieldErrorsWithoutRejectedValue() {
        FieldErrorDetail detail = FieldErrorDetail.of("countryCode", "Size", "Country code must be 2 characters");

        assertThat(detail.rejectedValue()).isNull();
        assertThat(detail.hasRejectedValue()).isFalse();
    }

    @Test
    void requiresFieldCodeAndMessage() {
        assertThatThrownBy(() -> new FieldErrorDetail(null, "NotBlank", "Required", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("field is required");
        assertThatThrownBy(() -> new FieldErrorDetail("nameEn", null, "Required", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("code is required");
        assertThatThrownBy(() -> new FieldErrorDetail("nameEn", "NotBlank", null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("message is required");
    }
}
