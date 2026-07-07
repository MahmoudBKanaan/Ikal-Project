package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ApiResponseTest {

    @Test
    void successCreatesStandardSuccessEnvelope() {
        UUID requestId = UUID.randomUUID();

        ApiResponse<String> response = ApiResponse.success("ok", requestId, "en");

        assertThat(response.success()).isTrue();
        assertThat(response.data()).isEqualTo("ok");
        assertThat(response.error()).isNull();
        assertThat(response.meta().requestId()).isEqualTo(requestId);
        assertThat(response.meta().locale()).isEqualTo("en");
        assertThat(response.meta().timestamp()).isNotNull();
    }

    @Test
    void failureCreatesStandardFailureEnvelope() {
        UUID requestId = UUID.randomUUID();
        ApiError error = new ApiError(
                "validation.failed",
                "Validation failed",
                "Validation failed AR",
                List.of("name is required"));

        ApiResponse<String> response = ApiResponse.failure(error, requestId, "ar");

        assertThat(response.success()).isFalse();
        assertThat(response.data()).isNull();
        assertThat(response.error()).isEqualTo(error);
        assertThat(response.meta().requestId()).isEqualTo(requestId);
        assertThat(response.meta().locale()).isEqualTo("ar");
        assertThat(response.meta().timestamp()).isNotNull();
    }

    @Test
    void successEnvelopeCannotContainError() {
        ApiMeta meta = new ApiMeta(UUID.randomUUID(), Instant.now(), "en");
        ApiError error = new ApiError("unexpected", "Unexpected error", null, List.of());

        assertThatThrownBy(() -> new ApiResponse<>(true, "data", error, meta))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("success response must not contain an error");
    }

    @Test
    void failureEnvelopeRequiresError() {
        ApiMeta meta = new ApiMeta(UUID.randomUUID(), Instant.now(), "en");

        assertThatThrownBy(() -> new ApiResponse<>(false, null, null, meta))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("failure response must contain an error");
    }

    @Test
    void envelopeRequiresMetadata() {
        assertThatThrownBy(() -> new ApiResponse<>(true, "data", null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("meta is required");
    }

    @Test
    void metadataRequiresRequestIdTimestampAndLocale() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThatThrownBy(() -> new ApiMeta(null, timestamp, "en"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("requestId is required");
        assertThatThrownBy(() -> new ApiMeta(requestId, null, "en"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("timestamp is required");
        assertThat(new ApiMeta(requestId, timestamp, null).locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
    }

    @Test
    void errorRequiresCodeAndMessageAndDefensivelyCopiesDetails() {
        List<String> details = new ArrayList<>();
        details.add("name is required");

        ApiError error = new ApiError("validation.failed", "Validation failed", "Validation failed AR", details);
        details.add("status is required");

        assertThat(error.details()).containsExactly("name is required");
        assertThatThrownBy(() -> error.details().add("another detail"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(new ApiError("validation.failed", "Validation failed", null, null).details()).isEmpty();
        assertThatThrownBy(() -> new ApiError(null, "Validation failed", null, List.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("code is required");
        assertThatThrownBy(() -> new ApiError("validation.failed", null, null, List.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("message is required");
    }
}
