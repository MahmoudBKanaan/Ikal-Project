package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobApplicationTest {

    @Test
    void createsSubmittedTenantScopedApplicationAndPreservesArabicApplicantContent() {
        UUID companyId = UUID.randomUUID();
        UUID jobPostId = UUID.randomUUID();
        UUID cvFileId = UUID.randomUUID();
        Instant submittedAt = Instant.parse("2026-07-14T10:00:00Z");

        JobApplication application = new JobApplication(companyId, jobPostId,
                " سارة العتيبي ", " SARA@EXAMPLE.COM ", " +966 50 123 4567 ",
                cvFileId, " لدي خبرة في إدارة عمليات المطاعم. ", submittedAt);

        assertThat(application.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(application.getJobPostId()).isEqualTo(jobPostId);
        assertThat(application.getApplicantName()).isEqualTo("سارة العتيبي");
        assertThat(application.getApplicantEmail()).isEqualTo("sara@example.com");
        assertThat(application.getApplicantPhone()).isEqualTo("+966 50 123 4567");
        assertThat(application.getCvFileId()).isEqualTo(cvFileId);
        assertThat(application.getCoverLetter()).isEqualTo(" لدي خبرة في إدارة عمليات المطاعم. ");
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);
        assertThat(application.getSubmittedAt()).isEqualTo(submittedAt);
    }

    @Test
    void supportsOptionalCvAndCoverLetter() {
        JobApplication application = application(null, " ");

        assertThat(application.getCvFileId()).isNull();
        assertThat(application.getCoverLetter()).isNull();
    }

    @Test
    void enforcesApplicationLifecycleAndTerminalOutcomes() {
        JobApplication application = application(null, null);

        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        application.changeStatus(JobApplicationStatus.SHORTLISTED);
        application.changeStatus(JobApplicationStatus.INTERVIEW);
        application.changeStatus(JobApplicationStatus.ACCEPTED);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.ACCEPTED);
        assertThatThrownBy(() -> application.changeStatus(JobApplicationStatus.REJECTED))
                .isInstanceOf(IllegalStateException.class);
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.ACCEPTED);
    }

    @Test
    void rejectsInvalidPiiUnsafeCoverLetterAndMissingSubmissionTime() {
        assertThatThrownBy(() -> new JobApplication(UUID.randomUUID(), UUID.randomUUID(),
                "Applicant", "invalid-email", "+966500000000", null, null, Instant.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("applicantEmail is invalid");
        assertThatThrownBy(() -> new JobApplication(UUID.randomUUID(), UUID.randomUUID(),
                "Applicant", "applicant@example.com", " ", null, null, Instant.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("applicantPhone is required");
        assertThatThrownBy(() -> new JobApplication(UUID.randomUUID(), UUID.randomUUID(),
                "Applicant", "applicant@example.com", "+966500000000", null,
                "<script>alert(1)</script>", Instant.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("coverLetter is invalid");
        assertThatThrownBy(() -> new JobApplication(UUID.randomUUID(), UUID.randomUUID(),
                "Applicant", "applicant@example.com", "+966500000000", null, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("submittedAt is required");
    }

    @Test
    void mapsApplicantPiiAsImmutableAndStatusAsStableEnumName() throws Exception {
        assertThat(JobApplication.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(IkalScopedEntity.class).isAssignableFrom(JobApplication.class);
        assertImmutableRequired("jobPostId", "job_post_id");
        assertImmutableRequired("applicantName", "applicant_name");
        assertImmutableRequired("applicantEmail", "applicant_email");
        assertImmutableRequired("applicantPhone", "applicant_phone");
        assertImmutableRequired("submittedAt", "submitted_at");
        var status = JobApplication.class.getDeclaredField("status");
        assertThat(status.getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(status.getAnnotation(Column.class).nullable()).isFalse();
    }

    private static void assertImmutableRequired(String field, String columnName) throws Exception {
        Column column = JobApplication.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    private static JobApplication application(UUID cvFileId, String coverLetter) {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", cvFileId, coverLetter,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
