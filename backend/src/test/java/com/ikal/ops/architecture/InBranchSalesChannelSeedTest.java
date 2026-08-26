package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class InBranchSalesChannelSeedTest {
    private static final Pattern IN_BRANCH_ENUM_CONSTANT = Pattern.compile(
            "(?s)\\benum\\b[^\\{]*\\{[^}]*\\bIN_BRANCH\\b");
    private static final Path MIGRATION = Path.of(
            "src/main/resources/db/migration/V46__seed_platform_public_sales_channels.sql");

    @Test
    void seedsCanonicalActivePublicInBranchChannelWithStableIdentity() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql).contains(
                "('00000000-0000-0000-0000-000000000302', 'IN_BRANCH', "
                        + "'In Branch', 'داخل الفرع', 'PUBLIC', 'ACTIVE')");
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
        assertThat(Files.readString(MIGRATION, StandardCharsets.UTF_8)).contains("'IN_BRANCH'");
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java"))) {
            assertThat(sources.filter(path -> path.toString().endsWith(".java"))
                    .map(InBranchSalesChannelSeedTest::read)
                    .anyMatch(source -> IN_BRANCH_ENUM_CONSTANT.matcher(source).find())).isFalse();
        }
    }

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
