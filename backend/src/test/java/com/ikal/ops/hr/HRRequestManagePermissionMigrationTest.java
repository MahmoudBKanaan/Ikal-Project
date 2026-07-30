package com.ikal.ops.hr;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class HRRequestManagePermissionMigrationTest {
    @Test
    void managePermissionIsBilingualAndIdempotentlySeeded() throws Exception {
        String sql = Files.readString(Path.of("src", "main", "resources", "db", "migration",
                "V135__seed_hr_request_manage_permission.sql"));
        assertThat(sql).contains("'hr.request.manage'")
                .contains("'Approve and reject HR requests'")
                .contains("'الموافقة على طلبات الموارد البشرية ورفضها'")
                .contains("ON CONFLICT (code) DO UPDATE");
    }
}
