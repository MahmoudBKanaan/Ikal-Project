package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.api.HRRequestManagementController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class HRRequestListSecurityTest {
    @Test
    void requestListRequiresReadPermissionAtHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = HRRequestManagementController.class.getDeclaredMethod("searchHRRequests",
                com.ikal.ops.security.CurrentUser.class, java.util.UUID.class,
                com.ikal.ops.hr.domain.HRRequestStatus.class);

        assertThat(security)
                .contains("HttpMethod.GET, \"/api/v1/hr/requests\"")
                .contains(".hasAuthority(\"hr.request.read\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('hr.request.read')");
    }
}
