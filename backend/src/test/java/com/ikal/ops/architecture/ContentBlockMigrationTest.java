package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ContentBlockMigrationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V94__create_content_blocks.sql");

    @Test
    void createsOrderedBilingualPageBlocksWithLifecycleConstraints() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE content_blocks")
                .contains("page_id UUID NOT NULL REFERENCES pages(id)")
                .contains("block_key VARCHAR(100) NOT NULL")
                .contains("content_en TEXT NOT NULL")
                .contains("content_ar TEXT NOT NULL")
                .contains("type VARCHAR(50) NOT NULL")
                .contains("sort_order INTEGER NOT NULL DEFAULT 0")
                .contains("CONSTRAINT uk_content_blocks_page_block_key UNIQUE (page_id, block_key)")
                .contains("ck_content_blocks_sort_order_non_negative")
                .contains("ck_content_blocks_type_valid")
                .contains("ck_content_blocks_status_valid")
                .contains("ix_content_blocks_page_id_sort_order")
                .contains("ON content_blocks (page_id, sort_order, block_key)");
    }
}
