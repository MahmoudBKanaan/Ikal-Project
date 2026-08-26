package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.recruitment.api.RecruitmentJobManagementController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class RecruitmentJobListSecurityTest {
    @Test
    void listRequiresRecruitmentManageAtHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = RecruitmentJobManagementController.class.getDeclaredMethod(
                "listRecruitmentJobs", com.ikal.ops.security.CurrentUser.class);

        assertThat(security)
                .contains("HttpMethod.GET, \"/api/v1/recruitment/jobs\"")
                .contains(".hasAuthority(\"recruitment.job.manage\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('recruitment.job.manage')");
    }
}
