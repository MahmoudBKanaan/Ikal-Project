package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.recruitment.api.RecruitmentJobManagementController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class RecruitmentJobManagementSecurityTest {
    @Test
    void createRouteRequiresRecruitmentManageAtBothHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = RecruitmentJobManagementController.class.getDeclaredMethod("createRecruitmentJob",
                com.ikal.ops.security.CurrentUser.class,
                com.ikal.ops.recruitment.dto.CreateJobPostRequest.class);

        assertThat(security)
                .contains("HttpMethod.POST, \"/api/v1/recruitment/jobs\"")
                .contains(".hasAuthority(\"recruitment.job.manage\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('recruitment.job.manage')");
    }

    @Test
    void updateRouteRequiresRecruitmentManageAtBothHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = RecruitmentJobManagementController.class.getDeclaredMethod("updateRecruitmentJob",
                java.util.UUID.class, com.ikal.ops.security.CurrentUser.class,
                com.ikal.ops.recruitment.dto.UpdateJobPostRequest.class);

        assertThat(security)
                .contains("HttpMethod.PATCH, \"/api/v1/recruitment/jobs/*\"")
                .contains(".hasAuthority(\"recruitment.job.manage\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('recruitment.job.manage')");
    }
}
