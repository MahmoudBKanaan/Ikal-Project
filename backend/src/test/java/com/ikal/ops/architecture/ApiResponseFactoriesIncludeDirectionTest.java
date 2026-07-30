package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;

/**
 * Guards SKB rule: all ApiResponse.success and ApiResponse.failure factories include direction.
 */
@Tag("unit")
class ApiResponseFactoriesIncludeDirectionTest {

    private static final Path API_RESPONSE =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ApiResponse.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentThatSuccessAndFailureFactoriesIncludeDirection() throws IOException {
        String source = Files.readString(API_RESPONSE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("ApiResponse.success")
                .contains("ApiResponse.failure")
                .contains("include direction")
                .contains("public static <T> ApiResponse<T> success")
                .contains("public static <T> ApiResponse<T> failure")
                .contains("requireDirection")
                .contains("ApiMeta.now")
                .contains("meta.direction");

        assertThat(standards)
                .contains("### ApiResponse factories must include direction")
                .contains(
                        "**Update all `ApiResponse.success` and `ApiResponse.failure` factory methods to include direction.**");
    }

    @Test
    void should_includeDirectionOnEveryPublicSuccessFactory() {
        UUID requestId = UUID.randomUUID();

        assertThat(ApiResponse.success("d").meta().direction()).isNotBlank();
        assertThat(ApiResponse.success("d", ApiMeta.now(requestId, "en")).meta().direction()).isNotBlank();
        assertThat(ApiResponse.success("d", requestId, "en").meta().direction()).isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiResponse.success("d", requestId, "ar").meta().direction()).isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiResponse.success("d", requestId, "en", "RTL").meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
    }

    @Test
    void should_includeDirectionOnEveryPublicFailureFactory() {
        UUID requestId = UUID.randomUUID();
        ApiError error = ApiError.of("test.code", "test message");

        assertThat(ApiResponse.failure(error).meta().direction()).isNotBlank();
        assertThat(ApiResponse.failure(error, ApiMeta.now(requestId, "ar")).meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiResponse.failure(error, requestId, "en").meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
        assertThat(ApiResponse.failure(error, requestId, "ar").meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_RTL);
        assertThat(ApiResponse.failure(error, requestId, "ar", "LTR").meta().direction())
                .isEqualTo(ApiMeta.DIRECTION_LTR);
    }
}
