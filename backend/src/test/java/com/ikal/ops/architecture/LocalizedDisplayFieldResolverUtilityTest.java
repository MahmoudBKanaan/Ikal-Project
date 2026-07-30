package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add reusable localized display-field resolver.
 *
 * <p>SKB §8.4 / §8.5 — public display fields resolved from locale.
 */
@Tag("unit")
class LocalizedDisplayFieldResolverUtilityTest {

    private static final Path UTILITY = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "i18n",
            "LocalizedDisplayFieldResolver.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path COMMON_README = Path.of("docs", "modules", "common", "README.md");

    @Test
    void should_documentLocalizedDisplayFieldResolver() throws IOException {
        String utility = Files.readString(UTILITY, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String readme = Files.readString(COMMON_README, StandardCharsets.UTF_8);

        assertThat(utility)
                .contains("Add reusable localized display-field resolver")
                .contains("displayName")
                .contains("displayTitle")
                .contains("displayDescription")
                .contains("BilingualText")
                .contains("prefersArabic");

        assertThat(standards)
                .contains("### Localized display-field resolver (mandatory)")
                .contains("**Add reusable localized display-field resolver.**")
                .contains("LocalizedDisplayFieldResolver");

        assertThat(readme).contains("LocalizedDisplayFieldResolver");
    }

    @Test
    void should_resolveDisplayFieldsByLocale() {
        assertThat(LocalizedDisplayFieldResolver.displayName("تشيزي بال", "CheesyPal", "ar"))
                .isEqualTo("تشيزي بال");
        assertThat(LocalizedDisplayFieldResolver.displayName("تشيزي بال", "CheesyPal", "en"))
                .isEqualTo("CheesyPal");
        assertThat(LocalizedDisplayFieldResolver.resolve(null, "CheesyPal", "ar")).isEqualTo("CheesyPal");
    }
}
