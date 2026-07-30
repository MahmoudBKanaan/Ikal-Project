package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ApiMeta}, including SKB direction rules:
 *
 * <ul>
 *   <li>Set {@code direction = RTL} for Arabic.
 *   <li>Set {@code direction = LTR} for English.
 * </ul>
 */
@Tag("unit")
class ApiMetaTest {

    @Test
    void createsMetadataWithRequestIdTimestampNormalizedLocaleAndDirection() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        ApiMeta meta = ApiMeta.of(requestId, timestamp, " AR ");

        assertThat(meta.requestId()).isEqualTo(requestId);
        assertThat(meta.timestamp()).isEqualTo(timestamp);
        assertThat(meta.locale()).isEqualTo("ar");
        assertThat(meta.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void requestIdIsRequiredOnEveryApiMeta() {
        Instant timestamp = Instant.now();

        assertThatThrownBy(() -> new ApiMeta(null, timestamp, "en", ApiMeta.DIRECTION_LTR))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("requestId");

        assertThatThrownBy(() -> ApiMeta.of(null, timestamp, "en"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("requestId");

        assertThatThrownBy(() -> ApiMeta.now(null, "en"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("requestId");
    }

    @Test
    void includesDirectionFieldOnApiMeta() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        ApiMeta english = ApiMeta.of(requestId, timestamp, "en");
        ApiMeta arabic = ApiMeta.of(requestId, timestamp, "ar");
        ApiMeta arabicSaudi = ApiMeta.of(requestId, timestamp, "ar-SA");
        ApiMeta explicit = new ApiMeta(requestId, timestamp, "en", "rtl");

        assertThat(english.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(arabic.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(arabicSaudi.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(explicit.direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    /**
     * SKB: Set {@code direction = RTL} for Arabic.
     */
    @Test
    void setsDirectionRtlForArabic() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThat(ApiMeta.DIRECTION_RTL).isEqualTo("RTL");

        assertThat(ApiMeta.directionForLocale("ar")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.directionForLocale("AR")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.directionForLocale("ar-SA")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.directionForLocale("ar-sa")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.directionForLocale("ar_EG")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.directionForLocale(" ar ")).isEqualTo(ApiMeta.DIRECTION_RTL);

        assertThat(ApiMeta.of(requestId, timestamp, "ar").direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.of(requestId, timestamp, "ar-SA").direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.now(requestId, "ar").direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.now(requestId, "ar-SA").direction()).isEqualTo(ApiMeta.DIRECTION_RTL);

        assertThat(ApiResponse.success("ok", requestId, "ar").meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiResponse.failure(
                        new ApiError("x", "msg", null, java.util.List.of()), requestId, "ar")
                .meta()
                .direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);

        assertThat(ApiMeta.isArabicLocale("ar")).isTrue();
        assertThat(ApiMeta.isArabicLocale("ar-SA")).isTrue();
        assertThat(ApiMeta.isArabicLocale("en")).isFalse();
    }

    /**
     * SKB: Set {@code direction = LTR} for English.
     */
    @Test
    void setsDirectionLtrForEnglish() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThat(ApiMeta.DIRECTION_LTR).isEqualTo("LTR");
        assertThat(ApiMeta.DEFAULT_DIRECTION).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.DEFAULT_LOCALE).isEqualTo("en");

        assertThat(ApiMeta.directionForLocale("en")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale("EN")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale("en-US")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale("en-GB")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale("en_US")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale(" en ")).isEqualTo(ApiMeta.DIRECTION_LTR);

        assertThat(ApiMeta.of(requestId, timestamp, "en").direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.of(requestId, timestamp, "en-US").direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.now(requestId, "en").direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.now(requestId, "en-GB").direction()).isEqualTo(ApiMeta.DIRECTION_LTR);

        // Default / blank locale is English → LTR
        assertThat(ApiMeta.of(requestId, timestamp, null).locale()).isEqualTo("en");
        assertThat(ApiMeta.of(requestId, timestamp, null).direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.of(requestId, timestamp, " ").direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale(null)).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale(" ")).isEqualTo(ApiMeta.DIRECTION_LTR);

        assertThat(ApiResponse.success("ok", requestId, "en").meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiResponse.failure(
                        new ApiError("x", "msg", null, java.util.List.of()), requestId, "en")
                .meta()
                .direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);

        assertThat(ApiMeta.isEnglishLocale("en")).isTrue();
        assertThat(ApiMeta.isEnglishLocale("en-US")).isTrue();
        assertThat(ApiMeta.isEnglishLocale("ar")).isFalse();
    }

    @Test
    void defaultsBlankOrNullLocaleToEnglishAndLtr() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThat(ApiMeta.of(requestId, timestamp, null).locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(ApiMeta.of(requestId, timestamp, null).direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.of(requestId, timestamp, " ").locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(ApiMeta.of(requestId, timestamp, " ").direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void directionForLocaleMapsArabicToRtlAndEnglishToLtr() {
        assertThat(ApiMeta.directionForLocale("ar")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.directionForLocale("ar-sa")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.directionForLocale("AR_SA")).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiMeta.directionForLocale("en")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale("en-US")).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale(null)).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiMeta.directionForLocale(" ")).isEqualTo(ApiMeta.DIRECTION_LTR);
    }

    @Test
    void rejectsInvalidDirection() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThatThrownBy(() -> new ApiMeta(requestId, timestamp, "en", "sideways"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("direction must be LTR or RTL");
    }

    @Test
    void nowFactoryUsesCurrentTimestampAndDirection() {
        UUID requestId = UUID.randomUUID();
        Instant before = Instant.now();

        ApiMeta meta = ApiMeta.now(requestId, "en");

        assertThat(meta.requestId()).isEqualTo(requestId);
        assertThat(meta.locale()).isEqualTo("en");
        assertThat(meta.direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(meta.timestamp()).isAfterOrEqualTo(before);
        assertThat(meta.timestamp()).isBeforeOrEqualTo(Instant.now());

        assertThat(ApiMeta.now(requestId, "ar").direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void requiresRequestIdAndTimestamp() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThatThrownBy(() -> new ApiMeta(null, timestamp, "en", ApiMeta.DIRECTION_LTR))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("requestId is required");
        assertThatThrownBy(() -> new ApiMeta(requestId, null, "en", ApiMeta.DIRECTION_LTR))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("timestamp is required");
    }
}
