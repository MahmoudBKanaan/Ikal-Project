package com.ikal.ops.recruitment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.dto.ApplicantCvFileReceipt;
import com.ikal.ops.file.dto.ApplicantCvUploadGrant;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.recruitment.dto.PublicCvUploadRequest;
import com.ikal.ops.recruitment.service.PublicCvUploadService;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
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
class PublicCvUploadControllerTest {
    @Mock private PublicCvUploadService uploads;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RequestContextHolder.clear();
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicCvUploadController(uploads)).build();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.clear();
    }

    @Test
    void createsAnonymousPrivateCvUploadGrantAndForwardsTrustedClientIp() throws Exception {
        UUID jobId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        RequestContextHolder.set(RequestContext.anonymous(
                UUID.randomUUID(), "en", "203.0.113.10", "test-agent"));
        ApplicantCvUploadGrant grant = new ApplicantCvUploadGrant(ticketId, "one-time-token",
                "candidate.pdf", new SignedUploadUrl(URI.create("https://storage.example/put"),
                        Instant.parse("2026-07-14T12:05:00Z"),
                        Map.of("Content-Type", "application/pdf")));
        when(uploads.create(any(PublicCvUploadRequest.class),
                org.mockito.ArgumentMatchers.eq("203.0.113.10"))).thenReturn(grant);

        mockMvc.perform(post("/api/v1/public/job-applications/cv/upload-request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"jobPostId":"%s","originalFilename":"candidate.pdf",
                                 "contentType":"application/pdf","sizeBytes":1024,
                                 "captchaToken":"captcha-token"}
                                """.formatted(jobId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.uploadRequestId").value(ticketId.toString()))
                .andExpect(jsonPath("$.data.completionToken").value("one-time-token"))
                .andExpect(jsonPath("$.data.safeDisplayFilename").value("candidate.pdf"))
                .andExpect(jsonPath("$.data.storageKey").doesNotExist())
                .andExpect(jsonPath("$.data.ikalCompanyId").doesNotExist());
        verify(uploads).create(any(PublicCvUploadRequest.class),
                org.mockito.ArgumentMatchers.eq("203.0.113.10"));
    }

    @Test
    void completesUploadAndReturnsOnlyScanGatedFileReceipt() throws Exception {
        UUID ticketId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        when(uploads.complete(ticketId, "one-time-token")).thenReturn(
                new ApplicantCvFileReceipt(fileId, FileScanStatus.PENDING, FileStatus.PENDING));

        mockMvc.perform(post("/api/v1/public/job-applications/cv/upload-request/{id}/complete",
                        ticketId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completionToken\":\"one-time-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileId").value(fileId.toString()))
                .andExpect(jsonPath("$.data.scanStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.storageKey").doesNotExist())
                .andExpect(jsonPath("$.data.originalFilename").doesNotExist());
        verify(uploads).complete(ticketId, "one-time-token");
    }
}
