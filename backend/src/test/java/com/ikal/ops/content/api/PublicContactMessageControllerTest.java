package com.ikal.ops.content.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.content.dto.PublicContactMessageSubmissionResponse;
import com.ikal.ops.content.service.PublicContactMessageSubmissionService;
import java.time.Instant;
import java.util.UUID;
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
class PublicContactMessageControllerTest {
    @Mock private PublicContactMessageSubmissionService submissions;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicContactMessageController(submissions))
                .build();
    }

    @Test
    void createsContactMessageAndReturnsPiiFreeReceipt() throws Exception {
        UUID id = UUID.randomUUID();
        Instant submittedAt = Instant.parse("2026-07-15T08:00:00Z");
        when(submissions.submit(any(), eq("unknown"))).thenReturn(
                new PublicContactMessageSubmissionResponse(
                        id, ContactMessageStatus.NEW, submittedAt));

        mockMvc.perform(post("/api/v1/public/contact-messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new ObjectMapper().writeValueAsString(java.util.Map.of(
                                "senderName", "Ahmed",
                                "senderPhone", "+966501234567",
                                "senderEmail", "ahmed@example.com",
                                "messageBody", "Please contact me",
                                "sourcePage", "/contact",
                                "captchaToken", "private-token"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.status").value("NEW"))
                .andExpect(jsonPath("$.data.submittedAt").value(submittedAt.toString()))
                .andExpect(jsonPath("$.data.senderName").doesNotExist())
                .andExpect(jsonPath("$.data.senderPhone").doesNotExist())
                .andExpect(jsonPath("$.data.senderEmail").doesNotExist())
                .andExpect(jsonPath("$.data.messageBody").doesNotExist());
        verify(submissions).submit(any(), eq("unknown"));
    }

    @Test
    void rejectsBlankRequiredFieldsBeforeServiceInvocation() throws Exception {
        mockMvc.perform(post("/api/v1/public/contact-messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senderName\":\" \",\"messageBody\":\" \"}"))
                .andExpect(status().isBadRequest());
    }
}
