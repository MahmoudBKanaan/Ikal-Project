package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.api.EmployeeManagementController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class EmployeeListSecurityTest {
    @Test
    void employeeListRequiresReadPermissionAtHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = EmployeeManagementController.class.getDeclaredMethod("searchEmployees",
                com.ikal.ops.security.CurrentUser.class, java.util.UUID.class,
                java.util.UUID.class, java.util.UUID.class, java.util.UUID.class,
                com.ikal.ops.hr.domain.EmployeeStatus.class,
                com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator.class,
                String.class, Integer.class, Integer.class);

        assertThat(security)
                .contains("HttpMethod.GET, \"/api/v1/hr/employees\"")
                .contains(".hasAuthority(\"hr.employee.read\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('hr.employee.read')");
    }
}
