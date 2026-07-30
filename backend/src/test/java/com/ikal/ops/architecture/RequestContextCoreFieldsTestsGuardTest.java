package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add RequestContext tests for request ID, correlation ID, locale, and direction.
 *
 * <p>SKB §8.4 / §8.8 / §9.5 / §15.5 — dedicated tests must cover the four core context fields.
 */
@Tag("unit")
class RequestContextCoreFieldsTestsGuardTest {

    private static final Path REQUEST_CONTEXT =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "context", "RequestContext.java");
    private static final Path CORE_FIELDS_TEST = Path.of(
            "src", "test", "java", "com", "ikal", "ops", "common", "context", "RequestContextCoreFieldsTest.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentAndShipRequestContextTestsForCoreFields() throws IOException {
        String requestContext = Files.readString(REQUEST_CONTEXT, StandardCharsets.UTF_8);
        String coreFieldsTest = Files.readString(CORE_FIELDS_TEST, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(requestContext)
                .contains("requestId")
                .contains("correlationId")
                .contains("locale")
                .contains("direction")
                .contains("Add RequestContext tests for request ID, correlation ID, locale, and")
                .contains("direction.");

        assertThat(coreFieldsTest)
                .contains("Add RequestContext tests for request ID, correlation ID, locale, and direction")
                .contains("requestId")
                .contains("correlationId")
                .contains("locale")
                .contains("direction")
                .contains("anonymousContext_exposesRequestIdCorrelationIdLocaleAndDirectionTogether")
                .contains("filter_populatesRequestIdCorrelationIdLocaleAndDirectionFromHeaders")
                .contains("toApiMeta_reusesRequestIdLocaleAndDirection")
                .contains("RequestContextFilter");

        assertThat(standards)
                .contains("### RequestContext tests for request ID, correlation ID, locale, and direction (mandatory)")
                .contains(
                        "**Add RequestContext tests for request ID, correlation ID, locale, and direction.**")
                .contains("RequestContextCoreFieldsTest");
    }
}
