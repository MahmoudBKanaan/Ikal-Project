package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class BranchAvailabilityImplementationTest {
    private static final Path MENU_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V82__create_branch_availabilities.sql");

    @Test
    void implementationAndMigrationMatchSkbSectionNineteenThirteen() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/BranchAvailability.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/BranchAvailabilityRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/BranchAvailabilityResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/BranchAvailabilityMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE branch_availabilities")
                .contains("menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .contains("outlet_id UUID NOT NULL REFERENCES outlets(id)")
                .contains("available BOOLEAN NOT NULL")
                .contains("unavailable_reason_en VARCHAR(500)")
                .contains("unavailable_reason_ar VARCHAR(500)")
                .contains("uq_branch_availabilities_item_outlet")
                .contains("ck_branch_availabilities_reason_state");
    }
}
