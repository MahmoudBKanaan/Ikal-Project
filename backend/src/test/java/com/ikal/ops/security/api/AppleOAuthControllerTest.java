package com.ikal.ops.security.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.dto.AppleOAuthAttachmentResponse;
import com.ikal.ops.security.service.AppleOAuthAttachmentService;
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
class AppleOAuthControllerTest {
    @Mock private AppleOAuthAttachmentService service;
    @Mock private ClientIpResolver clientIpResolver;
    @Mock private LoginEndpointRateLimits rateLimits;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient()
                .when(clientIpResolver.resolve(org.mockito.ArgumentMatchers.any()))
                .thenReturn("127.0.0.1");
        mockMvc = MockMvcBuilders.standaloneSetup(
                new AppleOAuthController(service, clientIpResolver, rateLimits)).build();
    }

    @Test
    void attachesAppleIdentityWithoutReturningTokenOrNonce() throws Exception {
        UUID identityId = UUID.randomUUID();
        when(service.attach("signed-token", "mobile-nonce")).thenReturn(
                new AppleOAuthAttachmentResponse(identityId, LoginProvider.APPLE, null, true));

        mockMvc.perform(post("/api/v1/auth/oauth/apple")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"signed-token\",\"nonce\":\"mobile-nonce\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identityId").value(identityId.toString()))
                .andExpect(jsonPath("$.data.provider").value("APPLE"))
                .andExpect(jsonPath("$.data.idToken").doesNotExist())
                .andExpect(jsonPath("$.data.nonce").doesNotExist());
        verify(service).attach("signed-token", "mobile-nonce");
        verify(rateLimits).appleLogin("127.0.0.1");
    }

    @Test
    void rejectsMissingNonce() throws Exception {
        mockMvc.perform(post("/api/v1/auth/oauth/apple")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"signed-token\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsOversizedTokenAndNonceWithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/auth/oauth/apple")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + "x".repeat(8193) + "\",\"nonce\":\"nonce\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/auth/oauth/apple")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"token\",\"nonce\":\"" + "n".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest());

        org.mockito.Mockito.verifyNoInteractions(service);
    }
}
