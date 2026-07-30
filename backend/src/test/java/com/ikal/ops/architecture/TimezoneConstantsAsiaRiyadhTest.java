package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.time.IkalTimeZones;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add timezone constants for Asia/Riyadh.
 *
 * <p>SKB §18.1 — company default timezone Asia/Riyadh.
 */
@Tag("unit")
class TimezoneConstantsAsiaRiyadhTest {

    private static final Path IKAL_TIME_ZONES =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "time", "IkalTimeZones.java");
    private static final Path IKAL_COMPANY =
            Path.of("src", "main", "java", "com", "ikal", "ops", "organization", "domain", "IkalCompany.java");
    private static final Path TIMESTAMP_DOCS = Path.of("docs", "database", "TIMESTAMP_STANDARDS.md");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path COMMON_README = Path.of("docs", "modules", "common", "README.md");

    @Test
    void should_documentTimezoneConstantsForAsiaRiyadh() throws IOException {
        String timeZones = Files.readString(IKAL_TIME_ZONES, StandardCharsets.UTF_8);
        String company = Files.readString(IKAL_COMPANY, StandardCharsets.UTF_8);
        String timestampDocs = Files.readString(TIMESTAMP_DOCS, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String readme = Files.readString(COMMON_README, StandardCharsets.UTF_8);

        assertThat(timeZones)
                .contains("Add timezone constants for Asia/Riyadh")
                .contains("ASIA_RIYADH_ID")
                .contains("Asia/Riyadh")
                .contains("ZONE_ASIA_RIYADH")
                .contains("ZONE_UTC");

        assertThat(company)
                .contains("IkalTimeZones.ASIA_RIYADH_ID")
                .contains("IkalTimeZones.requireValidId");

        assertThat(timestampDocs)
                .contains("### Timezone constants for Asia/Riyadh (mandatory)")
                .contains("**Add timezone constants for Asia/Riyadh.**")
                .contains("IkalTimeZones");

        assertThat(standards)
                .contains("### Timezone constants for Asia/Riyadh (mandatory)")
                .contains("**Add timezone constants for Asia/Riyadh.**");

        assertThat(readme).contains("IkalTimeZones").contains("Asia/Riyadh");
    }

    @Test
    void should_exposeAsiaRiyadhAsDefaultBusinessZoneAtRuntime() {
        assertThat(IkalTimeZones.ASIA_RIYADH_ID).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.ZONE_ASIA_RIYADH).isEqualTo(ZoneId.of("Asia/Riyadh"));
        assertThat(IkalTimeZones.resolve(null).getId()).isEqualTo("Asia/Riyadh");
        assertThat(IkalTimeZones.defaultBusinessZone()).isEqualTo(ZoneId.of("Asia/Riyadh"));
    }
}
