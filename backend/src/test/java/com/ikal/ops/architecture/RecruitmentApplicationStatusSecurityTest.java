package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.recruitment.api.RecruitmentApplicationStatusController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class RecruitmentApplicationStatusSecurityTest {
    @Test
    void statusChangeRequiresRecruitmentManageAtHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = RecruitmentApplicationStatusController.class.getDeclaredMethod(
                "changeRecruitmentApplicationStatus", java.util.UUID.class,
                com.ikal.ops.security.CurrentUser.class,
                com.ikal.ops.recruitment.dto.ChangeJobApplicationStatusRequest.class,
                String.class);

        assertThat(security)
                .contains("HttpMethod.POST,")
                .contains("\"/api/v1/recruitment/applications/*/status\"")
                .contains(".hasAuthority(\"recruitment.application.manage\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('recruitment.application.manage')");
    }
}
