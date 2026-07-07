package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ApiMetaTest {

    @Test
    void createsMetadataWithRequestIdTimestampAndNormalizedLocale() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        ApiMeta meta = new ApiMeta(requestId, timestamp, " AR ");

        assertThat(meta.requestId()).isEqualTo(requestId);
        assertThat(meta.timestamp()).isEqualTo(timestamp);
        assertThat(meta.locale()).isEqualTo("ar");
    }

    @Test
    void defaultsBlankOrNullLocaleToEnglish() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThat(new ApiMeta(requestId, timestamp, null).locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
        assertThat(new ApiMeta(requestId, timestamp, " ").locale()).isEqualTo(ApiMeta.DEFAULT_LOCALE);
    }

    @Test
    void nowFactoryUsesCurrentTimestamp() {
        UUID requestId = UUID.randomUUID();
        Instant before = Instant.now();

        ApiMeta meta = ApiMeta.now(requestId, "en");

        assertThat(meta.requestId()).isEqualTo(requestId);
        assertThat(meta.locale()).isEqualTo("en");
        assertThat(meta.timestamp()).isAfterOrEqualTo(before);
        assertThat(meta.timestamp()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void requiresRequestIdAndTimestamp() {
        UUID requestId = UUID.randomUUID();
        Instant timestamp = Instant.now();

        assertThatThrownBy(() -> new ApiMeta(null, timestamp, "en"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("requestId is required");
        assertThatThrownBy(() -> new ApiMeta(requestId, null, "en"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("timestamp is required");
    }
}
