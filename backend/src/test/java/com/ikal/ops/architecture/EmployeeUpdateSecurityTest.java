package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.api.EmployeeUpdateController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class EmployeeUpdateSecurityTest {
    @Test
    void updateRequiresSensitivePermissionAtHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = EmployeeUpdateController.class.getDeclaredMethod("updateEmployee",
                java.util.UUID.class, com.ikal.ops.security.CurrentUser.class,
                com.ikal.ops.hr.dto.UpdateEmployeeRequest.class);

        assertThat(security)
                .contains("HttpMethod.PATCH, \"/api/v1/hr/employees/*\"")
                .contains(".hasAuthority(\"hr.employee.sensitive.update\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('hr.employee.sensitive.update')");
    }
}
