package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.PageSizeEnforcer;
import com.ikal.ops.common.api.PaginationRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

/**
 * Guards SKB rule: Add maximum page-size enforcement.
 *
 * <p>SKB §9.5 — pagination limits; oversized page sizes must be rejected.
 */
@Tag("unit")
class MaximumPageSizeEnforcementTest {

    private static final Path ENFORCER =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "PageSizeEnforcer.java");
    private static final Path PAGINATION_REQUEST = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "api", "PaginationRequest.java");
    private static final Path MAX_PAGE_SIZE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "MaxPageSize.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path APPLICATION_YML = Path.of("src", "main", "resources", "application.yml");

    @Test
    void should_documentMaximumPageSizeEnforcement() throws IOException {
        String enforcer = Files.readString(ENFORCER, StandardCharsets.UTF_8);
        String request = Files.readString(PAGINATION_REQUEST, StandardCharsets.UTF_8);
        String annotation = Files.readString(MAX_PAGE_SIZE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String yaml = Files.readString(APPLICATION_YML, StandardCharsets.UTF_8);

        assertThat(enforcer)
                .contains("Add maximum page-size enforcement")
                .contains("DEFAULT_MAX_PAGE_SIZE")
                .contains("rejected")
                .contains("not silently clamped")
                .contains("enforce(");

        assertThat(request)
                .contains("Add maximum page-size enforcement")
                .contains("PageSizeEnforcer.enforceDefault");

        assertThat(annotation)
                .contains("Add maximum page-size enforcement")
                .contains("PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE");

        assertThat(standards)
                .contains("### Maximum page-size enforcement (mandatory)")
                .contains("**Add maximum page-size enforcement.**")
                .contains("PageSizeEnforcer")
                .contains("@MaxPageSize")
                .contains("max-page-size");

        assertThat(yaml)
                .contains("max-page-size")
                .contains("Maximum page-size enforcement");
    }

    @Test
    void should_configureMaxPageSizeInApplicationYaml() {
        Properties props = loadYaml("application.yml");
        assertThat(props.getProperty("ikal.api.pagination.max-page-size"))
                .isEqualTo("${IKAL_API_MAX_PAGE_SIZE:100}");
        assertThat(props.getProperty("ikal.api.pagination.default-page-size"))
                .isEqualTo("${IKAL_API_DEFAULT_PAGE_SIZE:20}");
    }

    @Test
    void should_rejectOversizedPageSizeAtRuntime() {
        assertThat(PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE).isEqualTo(100);
        assertThatThrownBy(() -> PaginationRequest.of(0, 101))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PageSizeEnforcer.enforceDefault(101))
                .isInstanceOf(IllegalArgumentException.class);
        // Prove non-clamping: 101 is not reduced to 100.
        assertThatThrownBy(() -> PageSizeEnforcer.enforceDefault(101))
                .hasMessageNotContaining("return");
    }

    private static Properties loadYaml(String resourceName) {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource(resourceName));
        Properties properties = factory.getObject();
        assertThat(properties).isNotNull();
        return properties;
    }
}
