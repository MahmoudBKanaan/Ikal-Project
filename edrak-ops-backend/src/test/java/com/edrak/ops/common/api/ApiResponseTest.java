package com.edrak.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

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
        ApiError error = new ApiError("validation.failed", "Validation failed", "فشل التحقق", List.of("name is required"));

        ApiResponse<String> response = ApiResponse.failure(error, requestId, "ar");

        assertThat(response.success()).isFalse();
        assertThat(response.data()).isNull();
        assertThat(response.error()).isEqualTo(error);
        assertThat(response.meta().requestId()).isEqualTo(requestId);
        assertThat(response.meta().locale()).isEqualTo("ar");
        assertThat(response.meta().timestamp()).isNotNull();
    }
}
