package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ContentFaqMigrationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration", "V96__create_content_faqs.sql");

    @Test
    void createsOrderedBilingualFaqSchemaWithLifecycleConstraints() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE faqs")
                .contains("question_en VARCHAR(1000) NOT NULL")
                .contains("question_ar VARCHAR(1000) NOT NULL")
                .contains("answer_en TEXT NOT NULL")
                .contains("answer_ar TEXT NOT NULL")
                .contains("sort_order INTEGER NOT NULL DEFAULT 0")
                .contains("ck_faqs_sort_order_non_negative")
                .contains("ck_faqs_status_valid")
                .contains("ix_faqs_status_sort_order")
                .contains("version BIGINT NOT NULL DEFAULT 0");
    }
}
