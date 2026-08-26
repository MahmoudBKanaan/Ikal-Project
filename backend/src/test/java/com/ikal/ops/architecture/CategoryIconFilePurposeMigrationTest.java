package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CategoryIconFilePurposeMigrationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V245__support_category_icon_file_purposes.sql");

    @Test
    void categoryIconIsAllowedForBothUploadTicketsAndCompletedAssets() throws Exception {
        String sql = Files.readString(MIGRATION);

        assertThat(sql)
                .contains("ck_file_upload_tickets_purpose")
                .contains("ck_file_assets_purpose_valid")
                .contains("'CATEGORY_ICON'");
        assertThat(sql.split("'CATEGORY_ICON'", -1))
                .as("CATEGORY_ICON must be present in exactly both purpose constraints")
                .hasSize(3);
    }
}
