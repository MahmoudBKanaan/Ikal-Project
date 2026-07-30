package com.ikal.ops.security.api;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.SaudiMobileLoginChallengeResponse;
import com.ikal.ops.security.service.WhatsAppOtpLoginService;
import com.ikal.ops.security.service.OtpEndpointRateLimits;
import java.time.Instant;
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
class WhatsAppOtpControllerTest {
    @Mock private WhatsAppOtpLoginService service;
    @Mock private ClientIpResolver clientIpResolver;
    @Mock private OtpEndpointRateLimits rateLimits;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new WhatsAppOtpController(service, clientIpResolver, rateLimits)).build();
    }

    @Test
    void requestsWhatsAppChallengeWithoutReturningOtp() throws Exception {
        UUID id = UUID.randomUUID();
        when(clientIpResolver.resolve(org.mockito.ArgumentMatchers.any())).thenReturn("127.0.0.1");
        when(service.request("0500000000", "127.0.0.1")).thenReturn(
                new SaudiMobileLoginChallengeResponse(id, Instant.parse("2026-07-13T15:05:00Z")));

        mockMvc.perform(post("/api/v1/auth/otp/whatsapp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0500000000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationId").value(id.toString()))
                .andExpect(jsonPath("$.data.otp").doesNotExist());
        verify(rateLimits).whatsAppRequest("0500000000", "127.0.0.1");
    }

    @Test
    void verifiesWhatsAppOtpWithoutEchoingOtp() throws Exception {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(clientIpResolver.resolve(org.mockito.ArgumentMatchers.any())).thenReturn("127.0.0.1");
        when(service.verify(id, "123456")).thenReturn(
                new CustomerLoginResponse(userId, UUID.randomUUID(), UUID.randomUUID(), false));

        mockMvc.perform(post("/api/v1/auth/otp/whatsapp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"verificationId\":\"" + id + "\",\"otp\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.otp").doesNotExist());
        verify(rateLimits).whatsAppVerify(id, "127.0.0.1");
    }
}
