package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.file.dto.ApplicantCvFileReceipt;
import com.ikal.ops.file.dto.ApplicantCvUploadGrant;
import com.ikal.ops.recruitment.dto.PublicJobApplicationSubmissionResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class PublicApplicantDataIsolationTest {

    private static final String[] APPLICANT_DATA_FIELDS = {
            "applicantName", "applicantEmail", "applicantPhone", "cvFileId", "coverLetter"
    };

    @Test
    void publicApplicantReceiptsExposeOnlyOpaqueWorkflowMetadata() {
        assertThat(componentNames(PublicJobApplicationSubmissionResponse.class))
                .containsExactly("id", "jobPostId", "status", "submittedAt")
                .doesNotContain(APPLICANT_DATA_FIELDS);
        assertThat(componentNames(ApplicantCvFileReceipt.class))
                .containsExactly("fileId", "scanStatus", "status")
                .doesNotContain(APPLICANT_DATA_FIELDS);
        assertThat(componentNames(ApplicantCvUploadGrant.class))
                .containsExactly("uploadRequestId", "completionToken", "safeDisplayFilename", "upload")
                .doesNotContain(APPLICANT_DATA_FIELDS);
    }

    @Test
    void publicApplicantControllersCannotReadApplicantRecordsOrUseManagementProjections()
            throws Exception {
        String applicationController = source("recruitment/api/PublicJobApplicationController.java");
        String cvController = source("recruitment/api/PublicCvUploadController.java");

        assertThat(applicationController + cvController)
                .doesNotContain("@GetMapping", "JobApplicationRepository", "JobApplicationResponse",
                        "JobApplicationSummaryResponse", "ManagementJobApplication");
        assertThat(applicationController).contains("@PostMapping");
        assertThat(cvController).contains("@PostMapping");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName())
                .toArray(String[]::new);
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
