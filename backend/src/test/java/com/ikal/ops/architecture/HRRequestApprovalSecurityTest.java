package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.api.HRRequestApprovalController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class HRRequestApprovalSecurityTest {
    @Test
    void approvalRequiresManagePermissionAtHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = HRRequestApprovalController.class.getDeclaredMethod("approveHRRequest",
                java.util.UUID.class,
                com.ikal.ops.hr.dto.HRWorkflowDtos.HRRequestDecisionRequest.class,
                com.ikal.ops.security.CurrentUser.class);

        assertThat(security)
                .contains("\"/api/v1/hr/requests/*/approve\"")
                .contains(".hasAuthority(\"hr.request.manage\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('hr.request.manage')");
    }
}
