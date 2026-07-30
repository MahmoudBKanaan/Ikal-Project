package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add API tests for {@code ApiMeta.direction}.
 *
 * <p>SKB §8.8 / §15.3 — response meta must carry LTR/RTL; dedicated API tests must cover the wire
 * format.
 */
@Tag("unit")
class ApiMetaDirectionApiTestsGuardTest {

    private static final Path API_META =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ApiMeta.java");
    private static final Path DIRECTION_API_TEST =
            Path.of("src", "test", "java", "com", "ikal", "ops", "common", "api", "ApiMetaDirectionApiTest.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentAndShipApiTestsForApiMetaDirection() throws IOException {
        String apiMeta = Files.readString(API_META, StandardCharsets.UTF_8);
        String apiTest = Files.readString(DIRECTION_API_TEST, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(apiMeta)
                .contains("direction")
                .contains("DIRECTION_RTL")
                .contains("DIRECTION_LTR")
                .contains("directionForLocale")
                .contains("Set {@code direction = RTL} for Arabic")
                .contains("Set {@code direction = LTR} for English");

        assertThat(apiTest)
                .contains("Add API tests for {@code ApiMeta.direction}")
                .contains("meta.direction")
                .contains("DIRECTION_RTL")
                .contains("DIRECTION_LTR")
                .contains("Accept-Language")
                .contains("jsonPath(\"$.meta.direction\")")
                .contains("jacksonSerializesMetaDirectionAsTopLevelJsonField");

        assertThat(standards)
                .contains("### API tests for ApiMeta.direction (mandatory)")
                .contains("**Add API tests for `ApiMeta.direction`.**")
                .contains("ApiMetaDirectionApiTest");
    }
}
