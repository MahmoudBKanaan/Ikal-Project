package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Ensure request ID is included in every response meta.
 *
 * <p>SKB §9.5 / §15.3 — every {@link ApiResponse} carries {@code meta.requestId}.
 */
@Tag("unit")
class RequestIdIncludedInEveryResponseMetaTest {

    private static final Path API_RESPONSE =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ApiResponse.java");
    private static final Path API_META =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ApiMeta.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @AfterEach
    void clearContext() {
        RequestContextHolder.clear();
    }

    @Test
    void should_documentThatRequestIdIsIncludedInEveryResponseMeta() throws IOException {
        String responseSource = Files.readString(API_RESPONSE, StandardCharsets.UTF_8);
        String metaSource = Files.readString(API_META, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(responseSource)
                .contains("Ensure request ID is included in every response meta")
                .contains("requireRequestId")
                .contains("meta.requestId is required");

        assertThat(metaSource)
                .contains("Ensure request ID is included in every response meta")
                .contains("requestId is required");

        assertThat(standards)
                .contains("### Request ID in every response meta (mandatory)")
                .contains("**Ensure request ID is included in every response meta.**");
    }

    @Test
    void should_includeRequestIdOnEveryPublicSuccessFactory() {
        UUID requestId = UUID.randomUUID();

        assertThat(ApiResponse.success("d").meta().requestId()).isNotNull();
        assertThat(ApiResponse.success("d", ApiMeta.now(requestId, "en")).meta().requestId())
                .isEqualTo(requestId);
        assertThat(ApiResponse.success("d", requestId, "en").meta().requestId()).isEqualTo(requestId);
        assertThat(ApiResponse.success("d", requestId, "ar").meta().requestId()).isEqualTo(requestId);
        assertThat(ApiResponse.success("d", requestId, "en", "RTL").meta().requestId())
                .isEqualTo(requestId);
    }

    @Test
    void should_includeRequestIdOnEveryPublicFailureFactory() {
        UUID requestId = UUID.randomUUID();
        ApiError error = ApiError.of("test.code", "test message");

        assertThat(ApiResponse.failure(error).meta().requestId()).isNotNull();
        assertThat(ApiResponse.failure(error, ApiMeta.now(requestId, "ar")).meta().requestId())
                .isEqualTo(requestId);
        assertThat(ApiResponse.failure(error, requestId, "en").meta().requestId()).isEqualTo(requestId);
        assertThat(ApiResponse.failure(error, requestId, "ar").meta().requestId()).isEqualTo(requestId);
        assertThat(ApiResponse.failure(error, requestId, "ar", "LTR").meta().requestId())
                .isEqualTo(requestId);
    }

    @Test
    void should_useRequestContextRequestIdWhenBuildingDefaultSuccessEnvelope() {
        UUID requestId = UUID.randomUUID();
        RequestContextHolder.set(RequestContext.anonymous(requestId, "en"));

        ApiResponse<String> response = ApiResponse.success("ok");

        assertThat(response.meta().requestId()).isEqualTo(requestId);
    }

    @Test
    void should_useRequestContextRequestIdWhenBuildingDefaultFailureEnvelope() {
        UUID requestId = UUID.randomUUID();
        RequestContextHolder.set(RequestContext.anonymous(requestId, "ar"));
        ApiError error = ApiError.of("test.code", "test message");

        ApiResponse<Void> response = ApiResponse.failure(error);

        assertThat(response.meta().requestId()).isEqualTo(requestId);
    }
}
