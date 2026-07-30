package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ApiResponse}.
 *
 * <p>SKB: Ensure request ID is included in every response meta; all factories include direction.
 */
@Tag("unit")
class ApiResponseTest {

    @Test
    void allSuccessFactoriesIncludeRequestId() {
        UUID requestId = UUID.randomUUID();
        ApiMeta meta = ApiMeta.now(requestId, "en");

        ApiResponse<String> defaultSuccess = ApiResponse.success("ok");
        ApiResponse<String> withMeta = ApiResponse.success("ok", meta);
        ApiResponse<String> withLocale = ApiResponse.success("ok", requestId, "en");
        ApiResponse<String> withArabicLocale = ApiResponse.success("ok", requestId, "ar");
        ApiResponse<String> withExplicitDirection =
                ApiResponse.success("ok", requestId, "en", ApiMeta.DIRECTION_RTL);

        assertThat(defaultSuccess.meta().requestId()).isNotNull();
        assertThat(withMeta.meta().requestId()).isEqualTo(requestId);
        assertThat(withLocale.meta().requestId()).isEqualTo(requestId);
        assertThat(withArabicLocale.meta().requestId()).isEqualTo(requestId);
        assertThat(withExplicitDirection.meta().requestId()).isEqualTo(requestId);
    }

    @Test
    void allFailureFactoriesIncludeRequestId() {
        UUID requestId = UUID.randomUUID();
        ApiError error = new ApiError(
                "validation.failed",
                "Validation failed",
                "Validation failed AR",
                List.of("name is required"));
        ApiMeta meta = ApiMeta.now(requestId, "ar");

        ApiResponse<String> defaultFailure = ApiResponse.failure(error);
        ApiResponse<String> withMeta = ApiResponse.failure(error, meta);
        ApiResponse<String> withLocale = ApiResponse.failure(error, requestId, "ar");
        ApiResponse<String> withEnglishLocale = ApiResponse.failure(error, requestId, "en");
        ApiResponse<String> withExplicitDirection =
                ApiResponse.failure(error, requestId, "ar", ApiMeta.DIRECTION_LTR);

        assertThat(defaultFailure.meta().requestId()).isNotNull();
        assertThat(withMeta.meta().requestId()).isEqualTo(requestId);
        assertThat(withLocale.meta().requestId()).isEqualTo(requestId);
        assertThat(withEnglishLocale.meta().requestId()).isEqualTo(requestId);
        assertThat(withExplicitDirection.meta().requestId()).isEqualTo(requestId);
    }

    @Test
    void allSuccessFactoriesIncludeDirection() {
        UUID requestId = UUID.randomUUID();
        ApiMeta meta = ApiMeta.now(requestId, "en");

        ApiResponse<String> defaultSuccess = ApiResponse.success("ok");
        ApiResponse<String> withMeta = ApiResponse.success("ok", meta);
        ApiResponse<String> withLocale = ApiResponse.success("ok", requestId, "en");
        ApiResponse<String> withArabicLocale = ApiResponse.success("ok", requestId, "ar");
        ApiResponse<String> withExplicitDirection =
                ApiResponse.success("ok", requestId, "en", ApiMeta.DIRECTION_RTL);

        assertThat(defaultSuccess.meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(withMeta.meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(withLocale.meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(withArabicLocale.meta().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(withExplicitDirection.meta().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);

        assertThat(defaultSuccess.meta().direction()).isNotBlank();
        assertThat(withMeta.meta().direction()).isNotBlank();
        assertThat(withLocale.meta().direction()).isNotBlank();
        assertThat(withArabicLocale.meta().direction()).isNotBlank();
        assertThat(withExplicitDirection.meta().direction()).isNotBlank();
    }

    @Test
    void allFailureFactoriesIncludeDirection() {
        UUID requestId = UUID.randomUUID();
        ApiError error = new ApiError(
                "validation.failed",
                "Validation failed",
                "Validation failed AR",
                List.of("name is required"));
        ApiMeta meta = ApiMeta.now(requestId, "ar");

        ApiResponse<String> defaultFailure = ApiResponse.failure(error);
        ApiResponse<String> withMeta = ApiResponse.failure(error, meta);
        ApiResponse<String> withLocale = ApiResponse.failure(error, requestId, "ar");
        ApiResponse<String> withEnglishLocale = ApiResponse.failure(error, requestId, "en");
        ApiResponse<String> withExplicitDirection =
                ApiResponse.failure(error, requestId, "ar", ApiMeta.DIRECTION_LTR);

        assertThat(defaultFailure.meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(withMeta.meta().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(withLocale.meta().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(withEnglishLocale.meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(withExplicitDirection.meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);

        assertThat(defaultFailure.meta().direction()).isNotBlank();
        assertThat(withMeta.meta().direction()).isNotBlank();
        assertThat(withLocale.meta().direction()).isNotBlank();
        assertThat(withEnglishLocale.meta().direction()).isNotBlank();
        assertThat(withExplicitDirection.meta().direction()).isNotBlank();
    }

    @Test
    void successCreatesStandardSuccessEnvelopeWithLtrDirectionForEnglish() {
        UUID requestId = UUID.randomUUID();

        ApiResponse<String> response = ApiResponse.success("ok", requestId, "en");

        assertThat(response.success()).isTrue();
        assertThat(response.data()).isEqualTo("ok");
        assertThat(response.error()).isNull();
        assertThat(response.meta().requestId()).isEqualTo(requestId);
        assertThat(response.meta().locale()).isEqualTo("en");
        assertThat(response.meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(response.meta().timestamp()).isNotNull();
    }

    @Test
    void failureCreatesStandardFailureEnvelopeWithRtlDirectionForArabic() {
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
        assertThat(response.meta().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(response.meta().timestamp()).isNotNull();
    }

    @Test
    void successEnvelopeSetsDirectionRtlForArabicLocale() {
        UUID requestId = UUID.randomUUID();

        ApiResponse<String> response = ApiResponse.success("ok", requestId, "ar-SA");

        assertThat(response.meta().locale()).isEqualTo("ar-sa");
        assertThat(response.meta().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void successEnvelopeSetsDirectionLtrForEnglishLocaleVariants() {
        UUID requestId = UUID.randomUUID();

        assertThat(ApiResponse.success("ok", requestId, "en-US").meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiResponse.success("ok", requestId, "en-GB").meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void successWithMetaRequiresDirection() {
        // ApiMeta always normalizes direction, so a valid meta always has direction.
        ApiMeta meta = ApiMeta.of(UUID.randomUUID(), Instant.now(), "en");
        assertThat(ApiResponse.success("ok", meta).meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void failureWithMetaRequiresErrorAndDirection() {
        ApiError error = new ApiError("x", "msg", null, List.of());
        ApiMeta meta = ApiMeta.of(UUID.randomUUID(), Instant.now(), "ar");

        assertThat(ApiResponse.failure(error, meta).meta().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThatThrownBy(() -> ApiResponse.failure(null, meta))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("error is required");
        assertThatThrownBy(() -> ApiResponse.failure(error, (ApiMeta) null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("meta is required");
    }

    @Test
    void successEnvelopeCannotContainError() {
        ApiMeta meta = ApiMeta.of(UUID.randomUUID(), Instant.now(), "en");
        ApiError error = new ApiError("unexpected", "Unexpected error", null, List.of());

        assertThatThrownBy(() -> new ApiResponse<>(true, "data", error, meta))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("success response must not contain an error");
    }

    @Test
    void failureEnvelopeRequiresError() {
        ApiMeta meta = ApiMeta.of(UUID.randomUUID(), Instant.now(), "en");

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
    void metadataIncludesDirectionAndDefaultsLocale() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThatThrownBy(() -> new ApiMeta(null, timestamp, "en", ApiMeta.DIRECTION_LTR))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("requestId is required");
        assertThatThrownBy(() -> new ApiMeta(requestId, null, "en", ApiMeta.DIRECTION_LTR))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("timestamp is required");
        assertThat(ApiMeta.of(requestId, timestamp, null).locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(ApiMeta.of(requestId, timestamp, null).direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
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
