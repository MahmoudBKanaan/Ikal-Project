package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class IkalAppSalesChannelSeedTest {
    private static final Path MIGRATION = Path.of(
            "src/main/resources/db/migration/V46__seed_platform_public_sales_channels.sql");

    @Test
    void seedsCanonicalActivePublicIkalAppChannelWithStableIdentity() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql).contains(
                "('00000000-0000-0000-0000-000000000301', 'IKAL_APP', "
                        + "'Ikal App', 'تطبيق إكال', 'PUBLIC', 'ACTIVE')");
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
    void channelIdentityIsDatabaseSeedDataRatherThanJavaEnumIdentity() throws Exception {
        assertThat(Files.readString(MIGRATION, StandardCharsets.UTF_8)).contains("'IKAL_APP'");
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java"))) {
            assertThat(sources.filter(path -> path.toString().endsWith(".java"))
                    .map(IkalAppSalesChannelSeedTest::read)
                    .anyMatch(source -> source.contains("IKAL_APP"))).isFalse();
        }
    }

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }
}
