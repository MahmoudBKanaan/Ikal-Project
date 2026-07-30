package com.ikal.ops.security.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.dto.GoogleOAuthAttachmentResponse;
import com.ikal.ops.security.service.GoogleOAuthAttachmentService;
import com.ikal.ops.security.service.LoginEndpointRateLimits;
import com.ikal.ops.common.context.ClientIpResolver;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class GoogleOAuthControllerTest {
    @Mock private GoogleOAuthAttachmentService attachmentService;
    @Mock private ClientIpResolver clientIpResolver;
    @Mock private LoginEndpointRateLimits rateLimits;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient()
                .when(clientIpResolver.resolve(org.mockito.ArgumentMatchers.any()))
                .thenReturn("127.0.0.1");
        mockMvc = MockMvcBuilders.standaloneSetup(
                new GoogleOAuthController(attachmentService, clientIpResolver, rateLimits)).build();
    }

    @Test
    void attachesGoogleIdentityWithoutReturningIdToken() throws Exception {
        UUID identityId = UUID.randomUUID();
        when(attachmentService.attach("signed-google-token")).thenReturn(
                new GoogleOAuthAttachmentResponse(identityId, LoginProvider.GOOGLE, "user@example.com", true));

        mockMvc.perform(post("/api/v1/auth/oauth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"signed-google-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identityId").value(identityId.toString()))
                .andExpect(jsonPath("$.data.provider").value("GOOGLE"))
                .andExpect(jsonPath("$.data.idToken").doesNotExist());
        verify(attachmentService).attach("signed-google-token");
        verify(rateLimits).googleLogin("127.0.0.1");
    }

    @Test
    void rejectsBlankGoogleToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/oauth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsOversizedGoogleTokenWithoutCallingAttachmentService() throws Exception {
        mockMvc.perform(post("/api/v1/auth/oauth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + "x".repeat(8193) + "\"}"))
                .andExpect(status().isBadRequest());

        org.mockito.Mockito.verifyNoInteractions(attachmentService);
    }
}
