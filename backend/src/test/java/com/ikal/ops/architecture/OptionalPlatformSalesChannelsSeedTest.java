package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class OptionalPlatformSalesChannelsSeedTest {

    private static final Path MIGRATION = Path.of(
            "src/main/resources/db/migration/V47__seed_platform_optional_sales_channels.sql");

    @Test
    void migrationSeedsSkbOptionalPlatformChannelsAsInactiveDefaults() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("INSERT INTO sales_channels")
                .contains(
                        "('00000000-0000-0000-0000-000000000306', 'HUNGERSTATION', "
                                + "'HungerStation', 'هنقرستيشن', 'PLATFORM', 'INACTIVE')",
                        "('00000000-0000-0000-0000-000000000307', 'JAHEZ', "
                                + "'Jahez', 'جاهز', 'PLATFORM', 'INACTIVE')")
                .contains("'PLATFORM', 'INACTIVE'")
                .contains("ON CONFLICT (code) DO UPDATE SET")
                .doesNotContain("'IKAL_APP'", "'IN_BRANCH'", "'DRIVE_THROUGH'", "'PHONE'",
                        "'WHATSAPP'")
                .doesNotContain("status = EXCLUDED.status");
    }

    @Test
    void optionalChannelIdentitiesRemainDatabaseDataRatherThanJavaEnumValues() throws Exception {
        assertThat(Path.of(
                "src/main/java/com/ikal/ops/platformorder/domain/SalesChannelCode.java"))
                .doesNotExist();
        String typeEnum = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/platformorder/domain/SalesChannelType.java"),
                StandardCharsets.UTF_8);
        assertThat(typeEnum).doesNotContain("HUNGERSTATION", "JAHEZ");
    }
}
