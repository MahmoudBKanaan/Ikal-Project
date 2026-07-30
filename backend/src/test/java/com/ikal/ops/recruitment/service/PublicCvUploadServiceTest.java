package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.dto.ApplicantCvUploadGrant;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.service.ApplicantCvUploadService;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.PublicCvUploadRequest;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import java.lang.reflect.Field;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PublicCvUploadServiceTest {
    @Mock private JobPostRepository jobs;
    @Mock private ApplicantCvUploadService files;
    @Mock private JobApplicationAbuseProtection abuseProtection;

    @Test
    void derivesCvTenantFromPublishedJobAndDelegatesToFileModule() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        JobPost job = new JobPost(companyId, "Barista", "باريستا",
                "Description", "الوصف", "Requirements", "المتطلبات", JobType.FULL_TIME);
        setId(job, jobId);
        job.publish(Instant.parse("2026-07-14T10:00:00Z"));
        when(jobs.findByIdAndStatusAndDeletedAtIsNull(jobId, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(job));
        ApplicantCvUploadGrant expected = new ApplicantCvUploadGrant(UUID.randomUUID(), "token",
                "candidate.pdf", new SignedUploadUrl(URI.create("https://storage.example/put"),
                        Instant.parse("2026-07-14T10:05:00Z"), Map.of()));
        when(files.create(companyId, "candidate.pdf", "application/pdf", 1024,
                "203.0.113.10")).thenReturn(expected);
        PublicCvUploadService service = new PublicCvUploadService(jobs, files, abuseProtection);

        assertThat(service.create(new PublicCvUploadRequest(jobId, "candidate.pdf",
                "application/pdf", 1024, "captcha-token"), "203.0.113.10")).isSameAs(expected);
        verify(abuseProtection).verify("203.0.113.10", "captcha-token");
        verify(files).create(companyId, "candidate.pdf", "application/pdf", 1024,
                "203.0.113.10");
    }

    @Test
    void doesNotIssueUploadForMissingDraftClosedOrDeletedJob() {
        UUID jobId = UUID.randomUUID();
        when(jobs.findByIdAndStatusAndDeletedAtIsNull(jobId, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.empty());
        PublicCvUploadService service = new PublicCvUploadService(jobs, files, abuseProtection);

        assertThatThrownBy(() -> service.create(new PublicCvUploadRequest(jobId,
                "candidate.pdf", "application/pdf", 1024, "captcha-token"), "203.0.113.10"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(files, never()).create(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any());
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
