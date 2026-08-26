package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ReusableSpecificationOrderSnapshotMigrationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V240__support_reusable_specification_order_snapshots.sql");

    @Test
    void snapshotIdentityAcceptsBothSpecificationModels() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("DROP CONSTRAINT IF EXISTS order_item_specification_options_specification_id_fkey")
                .contains("DROP CONSTRAINT IF EXISTS order_item_specification_options_option_id_fkey")
                .contains("item_specifications or specification_groups")
                .contains("item_specification_options or specification_group_options");
    }
}
