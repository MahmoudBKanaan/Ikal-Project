package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class PublicSalesChannelsSeedTest {

    private static final Path MIGRATION = Path.of(
            "src/main/resources/db/migration/V46__seed_platform_public_sales_channels.sql");

    @Test
    void migrationSeedsExactlyTheSkbPublicSalesChannelCodesAsActiveDatabaseRecords() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("INSERT INTO sales_channels")
                .contains("'IKAL_APP'", "'IN_BRANCH'", "'DRIVE_THROUGH'", "'PHONE'", "'WHATSAPP'")
                .contains("'PUBLIC', 'ACTIVE'")
                .doesNotContain("'HUNGERSTATION'", "'JAHEZ'")
                .contains("ON CONFLICT (code) DO UPDATE SET");
    }
}
