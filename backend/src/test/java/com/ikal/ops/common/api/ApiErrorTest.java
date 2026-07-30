package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApiErrorTest {

    @Test
    void createsErrorWithImmutableDetails() {
        List<String> details = new ArrayList<>();
        details.add("name is required");

        ApiError error = new ApiError("validation.failed", "Validation failed", "Validation failed AR", details);
        details.add("status is required");

        assertThat(error.code()).isEqualTo("validation.failed");
        assertThat(error.message()).isEqualTo("Validation failed");
        assertThat(error.messageAr()).isEqualTo("Validation failed AR");
        assertThat(error.details()).containsExactly("name is required");
        assertThat(error.hasDetails()).isTrue();
        assertThat(error.hasArabicMessage()).isTrue();
        assertThatThrownBy(() -> error.details().add("another detail"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void supportsErrorsWithoutDetailsOrArabicMessage() {
        ApiError error = ApiError.of("security.unauthorized", "Authentication is required");

        assertThat(error.details()).isEmpty();
        assertThat(error.messageAr()).isNull();
        assertThat(error.hasDetails()).isFalse();
        assertThat(error.hasArabicMessage()).isFalse();
    }

    @Test
    void supportsErrorsWithArabicMessageAndNoDetails() {
        ApiError error = ApiError.of("validation.failed", "Validation failed", "Validation failed AR");

        assertThat(error.details()).isEmpty();
        assertThat(error.hasArabicMessage()).isTrue();
    }

    @Test
    void supportsImmutableStructuredFieldErrors() {
        List<FieldErrorDetail> fieldErrors = new ArrayList<>();
        fieldErrors.add(FieldErrorDetail.of("nameEn", "NotBlank", "English name is required"));

        ApiError error = new ApiError(
                "validation.failed",
                "Validation failed",
                "Validation failed AR",
                List.of(),
                fieldErrors);
        fieldErrors.add(FieldErrorDetail.of("countryCode", "Size", "Country code must be 2 characters"));

        assertThat(error.fieldErrors())
                .extracting(FieldErrorDetail::field)
                .containsExactly("nameEn");
        assertThat(error.hasFieldErrors()).isTrue();
        assertThatThrownBy(() -> error.fieldErrors().add(FieldErrorDetail.of("status", "NotBlank", "Status is required")))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void requiresCodeAndMessage() {
        assertThatThrownBy(() -> new ApiError(null, "Validation failed", null, List.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("code is required");
        assertThatThrownBy(() -> new ApiError("validation.failed", null, null, List.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("message is required");
    }
}
