package com.ikal.ops.recruitment;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.PublicCvUploadRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationSubmissionResponse;
import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ApplicantPiiProtectionTest {

    @Test
    void domainEntityCannotAccidentallySerializeApplicantPiiOrCvReference() throws Exception {
        UUID cvFileId = UUID.randomUUID();
        JobApplication application = new JobApplication(UUID.randomUUID(), UUID.randomUUID(),
                "Sensitive Applicant", "sensitive@example.com", "+966500000000", cvFileId,
                "Private cover letter", Instant.parse("2026-07-14T12:00:00Z"));

        String json = new ObjectMapper().findAndRegisterModules().writeValueAsString(application);

        assertThat(json)
                .doesNotContain("Sensitive Applicant", "sensitive@example.com", "+966500000000",
                        cvFileId.toString(), "Private cover letter", "applicantName",
                        "applicantEmail", "applicantPhone", "cvFileId", "coverLetter");
        for (String getter : new String[] {"getApplicantName", "getApplicantEmail",
                "getApplicantPhone", "getCvFileId", "getCoverLetter"}) {
            assertThat(JobApplication.class.getMethod(getter).getAnnotation(JsonIgnore.class))
                    .as(getter).isNotNull();
        }
    }

    @Test
    void publicSubmissionReceiptContainsNoApplicantPiiFields() {
        assertThat(PublicJobApplicationSubmissionResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .containsExactly("id", "jobPostId", "status", "submittedAt")
                .doesNotContain("applicantName", "applicantEmail", "applicantPhone",
                        "cvFileId", "coverLetter", "ikalCompanyId");
    }

    @Test
    void requestAndNotificationEventStringRepresentationsRedactApplicantSecrets() throws Exception {
        PublicJobApplicationRequest request = new PublicJobApplicationRequest(
                UUID.randomUUID(), "Sensitive Applicant", "sensitive@example.com",
                "+966500000000", UUID.randomUUID(), "Private cover letter", "captcha-secret");
        JobApplicationStatusChanged event = new JobApplicationStatusChanged(
                UUID.randomUUID(), "sensitive@example.com", "en",
                JobApplicationStatus.SUBMITTED, JobApplicationStatus.UNDER_REVIEW,
                UUID.randomUUID(), Instant.parse("2026-07-14T12:00:00Z"));
        PublicCvUploadRequest cv = new PublicCvUploadRequest(UUID.randomUUID(),
                "Applicant Full Name CV.pdf", "application/pdf", 1024, "captcha-secret");

        assertThat(request.toString())
                .contains("[REDACTED]")
                .doesNotContain("Sensitive Applicant", "sensitive@example.com",
                        "+966500000000", "Private cover letter", "captcha-secret");
        assertThat(event.toString())
                .contains("applicantEmail=[REDACTED]")
                .doesNotContain("sensitive@example.com");
        assertThat(cv.toString())
                .contains("originalFilename=[REDACTED]", "captchaToken=[REDACTED]")
                .doesNotContain("Applicant Full Name CV.pdf", "captcha-secret");

        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        assertThat(mapper.writeValueAsString(request))
                .doesNotContain("Sensitive Applicant", "sensitive@example.com",
                        "+966500000000", "Private cover letter", "captcha-secret");
        assertThat(mapper.writeValueAsString(event)).doesNotContain("sensitive@example.com");
        assertThat(mapper.writeValueAsString(cv))
                .doesNotContain("Applicant Full Name CV.pdf", "captcha-secret");
    }
}
