package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.api.EmployeeCreationController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class EmployeeCreationSecurityTest {
    @Test
    void employeeCreationRequiresManagePermissionAtHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = EmployeeCreationController.class.getDeclaredMethod("createEmployee",
                com.ikal.ops.security.CurrentUser.class,
                com.ikal.ops.hr.dto.CreateEmployeeRequest.class);

        assertThat(security)
                .contains("HttpMethod.POST, \"/api/v1/hr/employees\"")
                .contains(".hasAuthority(\"hr.employee.manage\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('hr.employee.manage')");
    }
}
