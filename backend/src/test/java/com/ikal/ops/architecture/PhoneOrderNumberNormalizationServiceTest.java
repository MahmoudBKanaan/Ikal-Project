package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.search.DefaultPhoneOrderNumberNormalizationService;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

/**
 * Guards SKB rule: Add reusable phone/order number normalization service.
 *
 * <p>SKB §8.6 — Normalize Arabic/Western numerals for phone/order search.
 */
@Tag("unit")
class PhoneOrderNumberNormalizationServiceTest {

    private static final Path SERVICE_IFACE = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "search",
            "PhoneOrderNumberNormalizationService.java");
    private static final Path SERVICE_IMPL = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "search",
            "DefaultPhoneOrderNumberNormalizationService.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentPhoneOrderNumberNormalizationService() throws IOException {
        String iface = Files.readString(SERVICE_IFACE, StandardCharsets.UTF_8);
        String impl = Files.readString(SERVICE_IMPL, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(iface)
                .contains("Add reusable phone/order number normalization service")
                .contains("normalizePhone")
                .contains("normalizeOrderNumber");

        assertThat(impl)
                .contains("Add reusable phone/order number normalization service")
                .contains("@Service")
                .contains("canonicalizeSaudiMobile")
                .contains("mapArabicIndicDigitToWestern");

        assertThat(standards)
                .contains("### Phone / order number normalization service (mandatory)")
                .contains("**Add reusable phone/order number normalization service.**")
                .contains("PhoneOrderNumberNormalizationService");
    }

    @Test
    void should_registerDefaultImplementationAsSpringService() {
        assertThat(DefaultPhoneOrderNumberNormalizationService.class.isAnnotationPresent(Service.class))
                .isTrue();
        assertThat(PhoneOrderNumberNormalizationService.class.isInterface()).isTrue();
    }

    @Test
    void should_normalizeSaudiPhoneConsistently() {
        PhoneOrderNumberNormalizationService service = new DefaultPhoneOrderNumberNormalizationService();
        assertThat(service.normalizePhone("0551234567"))
                .isEqualTo(service.normalizePhone("+966551234567"));
    }
}
