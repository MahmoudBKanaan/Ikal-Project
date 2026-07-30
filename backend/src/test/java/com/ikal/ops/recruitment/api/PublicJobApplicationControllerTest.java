package com.ikal.ops.recruitment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.PublicJobApplicationRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationSubmissionResponse;
import com.ikal.ops.recruitment.service.PublicJobApplicationSubmissionService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class PublicJobApplicationControllerTest {
    @Mock private PublicJobApplicationSubmissionService submissions;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RequestContextHolder.clear();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PublicJobApplicationController(submissions))
                .build();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.clear();
    }

    @Test
    void acceptsAnonymousApplicationAndReturnsPiiFreeReceipt() throws Exception {
        UUID jobId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        UUID cvFileId = UUID.randomUUID();
        RequestContextHolder.set(RequestContext.anonymous(
                UUID.randomUUID(), "ar-SA", "203.0.113.10", "test-agent"));
        when(submissions.submit(any(PublicJobApplicationRequest.class),
                org.mockito.ArgumentMatchers.eq("203.0.113.10")))
                .thenReturn(new PublicJobApplicationSubmissionResponse(applicationId, jobId,
                        JobApplicationStatus.SUBMITTED,
                        Instant.parse("2026-07-14T13:00:00Z")));

        mockMvc.perform(post("/api/v1/public/job-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "jobPostId": "%s",
                                  "applicantName": "Applicant",
                                  "applicantEmail": "applicant@example.com",
                                  "applicantPhone": "+966500000000",
                                  "cvFileId": "%s",
                                  "coverLetter": "Interested in this role",
                                  "captchaToken": "captcha-token"
                                }
                                """.formatted(jobId, cvFileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(applicationId.toString()))
                .andExpect(jsonPath("$.data.jobPostId").value(jobId.toString()))
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.submittedAt").value("2026-07-14T13:00:00Z"))
                .andExpect(jsonPath("$.data.applicantName").doesNotExist())
                .andExpect(jsonPath("$.data.applicantEmail").doesNotExist())
                .andExpect(jsonPath("$.data.applicantPhone").doesNotExist())
                .andExpect(jsonPath("$.data.cvFileId").doesNotExist())
                .andExpect(jsonPath("$.data.coverLetter").doesNotExist())
                .andExpect(jsonPath("$.data.ikalCompanyId").doesNotExist())
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));

        verify(submissions).submit(any(PublicJobApplicationRequest.class),
                org.mockito.ArgumentMatchers.eq("203.0.113.10"));
    }

    @Test
    void rejectsInvalidPublicFormBeforeSubmissionService() throws Exception {
        mockMvc.perform(post("/api/v1/public/job-applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "applicantName": "",
                                  "applicantEmail": "not-an-email",
                                  "applicantPhone": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(submissions, never()).submit(any(), any());
    }
}
