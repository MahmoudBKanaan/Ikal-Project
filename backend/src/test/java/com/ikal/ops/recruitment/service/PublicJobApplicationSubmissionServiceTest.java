package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobQuestion;
import com.ikal.ops.recruitment.domain.JobQuestionResponseType;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.PublicJobApplicationAnswerRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationSubmissionResponse;
import com.ikal.ops.recruitment.event.JobApplicationSubmittedEvent;
import com.ikal.ops.recruitment.repository.JobApplicationAnswerRepository;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import com.ikal.ops.recruitment.repository.JobQuestionRepository;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PublicJobApplicationSubmissionServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T13:00:00Z");

    @Mock private JobPostRepository jobPosts;
    @Mock private JobApplicationRepository applications;
    @Mock private JobQuestionRepository questions;
    @Mock private JobApplicationAnswerRepository answers;
    @Mock private FileAssetRepository files;
    @Mock private FileAsset cv;
    @Mock private JobApplicationAbuseProtection abuseProtection;
    @Mock private ApplicationEventPublisher events;
    private PublicJobApplicationSubmissionService service;

    @BeforeEach
    void setUp() {
        service = new PublicJobApplicationSubmissionService(jobPosts, applications, questions,
                answers, files, abuseProtection, events, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void submitsApplicationForPublishedJobUsingServerOwnedTenantStatusAndTime() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        UUID cvFileId = UUID.randomUUID();
        JobPost job = publishedJob(companyId, jobId);
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(jobId, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(job));
        when(files.findAccessibleByIdAndIkalCompanyId(cvFileId, companyId))
                .thenReturn(Optional.of(cv));
        when(cv.getPurpose()).thenReturn(FilePurpose.CV);
        when(cv.hasPassedVirusScan()).thenReturn(true);
        when(applications.save(any(JobApplication.class))).thenAnswer(invocation -> {
            JobApplication saved = invocation.getArgument(0);
            setId(saved, applicationId);
            return saved;
        });
        PublicJobApplicationRequest request = new PublicJobApplicationRequest(jobId,
                " Applicant ", " APPLICANT@EXAMPLE.COM ", " +966 50 000 0000 ", cvFileId,
                " Interested in this role. ", "captcha-token");

        PublicJobApplicationSubmissionResponse response =
                service.submit(request, "203.0.113.10");

        verify(abuseProtection).verify("203.0.113.10", "captcha-token");
        ArgumentCaptor<JobApplication> saved = ArgumentCaptor.forClass(JobApplication.class);
        verify(applications).save(saved.capture());
        assertThat(saved.getValue().getIkalCompanyId()).isEqualTo(companyId);
        assertThat(saved.getValue().getJobPostId()).isEqualTo(jobId);
        assertThat(saved.getValue().getApplicantName()).isEqualTo("Applicant");
        assertThat(saved.getValue().getApplicantEmail()).isEqualTo("applicant@example.com");
        assertThat(saved.getValue().getApplicantPhone()).isEqualTo("+966 50 000 0000");
        assertThat(saved.getValue().getCvFileId()).isEqualTo(cvFileId);
        assertThat(saved.getValue().getCoverLetter()).isEqualTo(" Interested in this role. ");
        assertThat(saved.getValue().getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);
        assertThat(saved.getValue().getSubmittedAt()).isEqualTo(NOW);
        assertThat(response).isEqualTo(new PublicJobApplicationSubmissionResponse(
                applicationId, jobId, JobApplicationStatus.SUBMITTED, NOW));

        ArgumentCaptor<JobApplicationSubmittedEvent> event =
                ArgumentCaptor.forClass(JobApplicationSubmittedEvent.class);
        verify(events).publishEvent(event.capture());
        assertThat(event.getValue()).isEqualTo(
                new JobApplicationSubmittedEvent(applicationId, jobId, companyId, NOW));
    }

    @Test
    void rejectsMissingDraftClosedOrDeletedJobWithoutPersistingPii() {
        UUID jobId = UUID.randomUUID();
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(jobId, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submit(request(jobId), "203.0.113.10"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("job.not_found_or_access_denied");

        verify(abuseProtection).verify("203.0.113.10", "captcha-token");
        verify(applications, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void abuseRejectionStopsJobLookupAndPersistence() {
        UUID jobId = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new IllegalArgumentException("challenge rejected"))
                .when(abuseProtection).verify("203.0.113.10", "captcha-token");

        assertThatThrownBy(() -> service.submit(request(jobId), "203.0.113.10"))
                .isInstanceOf(IllegalArgumentException.class);

        verify(jobPosts, never()).findByIdAndStatusAndDeletedAtIsNull(any(), any());
        verify(applications, never()).save(any());
    }

    @Test
    void rejectsMissingOrCrossTenantCvReferenceWithoutPersistingApplication()
            throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        UUID cvFileId = UUID.randomUUID();
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(jobId, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(publishedJob(companyId, jobId)));
        when(files.findAccessibleByIdAndIkalCompanyId(cvFileId, companyId))
                .thenReturn(Optional.empty());
        PublicJobApplicationRequest request = new PublicJobApplicationRequest(jobId,
                "Applicant", "applicant@example.com", "+966500000000", cvFileId,
                null, "captcha-token");

        assertThatThrownBy(() -> service.submit(request, "203.0.113.10"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("file.not_found_or_access_denied");

        verify(applications, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void rejectsFileModuleAssetThatIsNotACv() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        UUID cvFileId = UUID.randomUUID();
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(jobId, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(publishedJob(companyId, jobId)));
        when(files.findAccessibleByIdAndIkalCompanyId(cvFileId, companyId))
                .thenReturn(Optional.of(cv));
        when(cv.getPurpose()).thenReturn(FilePurpose.MENU_IMAGE);

        assertThatThrownBy(() -> service.submit(request(jobId, cvFileId), "203.0.113.10"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("file.not_found_or_access_denied");

        verify(applications, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void rejectsCvThatHasNotPassedFileModuleVirusScanning() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        UUID cvFileId = UUID.randomUUID();
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(jobId, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(publishedJob(companyId, jobId)));
        when(files.findAccessibleByIdAndIkalCompanyId(cvFileId, companyId))
                .thenReturn(Optional.of(cv));
        when(cv.getPurpose()).thenReturn(FilePurpose.CV);
        when(cv.hasPassedVirusScan()).thenReturn(false);

        assertThatThrownBy(() -> service.submit(request(jobId, cvFileId), "203.0.113.10"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("file.not_found_or_access_denied");

        verify(applications, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void requiresPublishedRequiredQuestionsAndPersistsValidatedAnswers() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        UUID questionId = UUID.randomUUID();
        JobPost job = publishedJob(companyId, jobId);
        JobQuestion question = new JobQuestion(companyId, jobId, "Why Ikal?", "لماذا إكال؟",
                JobQuestionResponseType.LONG_TEXT, true, List.of(), 0);
        setId(question, questionId);
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(jobId, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(job));
        when(questions.findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySortOrderAsc(
                jobId, companyId)).thenReturn(List.of(question));
        when(applications.save(any(JobApplication.class))).thenAnswer(invocation -> {
            JobApplication saved = invocation.getArgument(0);
            setId(saved, applicationId);
            return saved;
        });
        PublicJobApplicationRequest answered = new PublicJobApplicationRequest(jobId,
                "Applicant", "applicant@example.com", "+966500000000", null, null,
                "captcha-token", List.of(new PublicJobApplicationAnswerRequest(
                        questionId, List.of("Because the mission matters."))));

        service.submit(answered, "203.0.113.10");

        verify(answers).saveAll(any());

        PublicJobApplicationRequest missing = new PublicJobApplicationRequest(jobId,
                "Applicant", "applicant@example.com", "+966500000000", null, null,
                "captcha-token", List.of());
        assertThatThrownBy(() -> service.submit(missing, "203.0.113.10"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("required application question");
    }

    private static PublicJobApplicationRequest request(UUID jobId) {
        return request(jobId, null);
    }

    private static PublicJobApplicationRequest request(UUID jobId, UUID cvFileId) {
        return new PublicJobApplicationRequest(jobId, "Applicant", "applicant@example.com",
                "+966500000000", cvFileId, null, "captcha-token");
    }

    private static JobPost publishedJob(UUID companyId, UUID jobId) throws Exception {
        JobPost job = new JobPost(companyId, "Barista", "باريستا",
                "Description", "الوصف", "Requirements", "المتطلبات", JobType.FULL_TIME);
        setId(job, jobId);
        job.publish(Instant.parse("2026-07-13T12:00:00Z"));
        return job;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
