package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ApplicantPiiAccessArchitectureTest {
    @Test
    void applicantAndCvReadsShareStrongCompanyScopedPermission() throws Exception {
        String seed = Files.readString(Path.of("src", "main", "resources", "db", "migration",
                "V89__seed_recruitment_application_read_permission.sql"));
        String policy = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "policy", "RecruitmentApplicationPiiPolicy.java"));
        String download = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "file", "service", "SignedDownloadService.java"));

        assertThat(seed).contains("'recruitment.application.read'");
        assertThat(policy)
                .contains("recruitment.application.read")
                .contains("RequiredScope.ikalCompany");
        assertThat(download)
                .contains("FilePurpose.CV")
                .contains("RecruitmentApplicationPiiPolicy")
                .contains("applicantPiiPolicy.requireRead(actor, authorizedAsset.getIkalCompanyId())");
    }
}
