package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class DriveThroughSalesChannelSeedTest {
    private static final Path MIGRATION = Path.of(
            "src/main/resources/db/migration/V46__seed_platform_public_sales_channels.sql");

    @Test
    void seedsCanonicalActivePublicDriveThroughChannelWithStableIdentity() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql).contains(
                "('00000000-0000-0000-0000-000000000303', 'DRIVE_THROUGH', "
                        + "'Drive Through', 'الطلب من السيارة', 'PUBLIC', 'ACTIVE')");
    }

    @Test
    void seedIsIdempotentAndReconcilesCanonicalMutableFields() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ON CONFLICT (code) DO UPDATE SET")
                .contains("name_en = EXCLUDED.name_en")
                .contains("name_ar = EXCLUDED.name_ar")
                .contains("type = EXCLUDED.type")
                .contains("status = EXCLUDED.status")
                .contains("updated_at = now()");
    }

    @Test
    void channelIdentityRemainsDatabaseDataRatherThanJavaEnumIdentity() throws Exception {
        assertThat(Files.readString(MIGRATION, StandardCharsets.UTF_8))
                .contains("'DRIVE_THROUGH'");
        assertThat(Path.of(
                "src/main/java/com/ikal/ops/platformorder/domain/SalesChannelCode.java"))
                .doesNotExist();
        assertThat(Files.readString(Path.of(
                "src/main/java/com/ikal/ops/platformorder/domain/SalesChannelType.java"),
                StandardCharsets.UTF_8)).doesNotContain("DRIVE_THROUGH");
    }
}
