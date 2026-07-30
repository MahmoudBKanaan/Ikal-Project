package com.ikal.ops.security.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.SaudiMobileLoginChallengeResponse;
import com.ikal.ops.security.service.SaudiMobileLoginService;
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
class SaudiMobileLoginControllerTest {
    @Mock private SaudiMobileLoginService service;
    @Mock private ClientIpResolver clientIpResolver;
    @Mock private OtpEndpointRateLimits rateLimits;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new SaudiMobileLoginController(service, clientIpResolver, rateLimits)).build();
    }

    @Test
    void requestsChallengeWithoutReturningOtp() throws Exception {
        UUID id = UUID.randomUUID();
        Instant expiresAt = Instant.parse("2026-07-13T14:05:00Z");
        when(clientIpResolver.resolve(org.mockito.ArgumentMatchers.any())).thenReturn("127.0.0.1");
        when(service.request("0500000000", "127.0.0.1"))
                .thenReturn(new SaudiMobileLoginChallengeResponse(id, expiresAt));

        mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0500000000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationId").value(id.toString()))
                .andExpect(jsonPath("$.data.expiresAt").value("2026-07-13T14:05:00Z"))
                .andExpect(jsonPath("$.data.otp").doesNotExist());
        verify(service).request("0500000000", "127.0.0.1");
        verify(rateLimits).mobileRequest("0500000000", "127.0.0.1");
    }

    @Test
    void rejectsBlankOrOversizedPhoneWithoutCreatingChallenge() throws Exception {
        mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + "5".repeat(51) + "\"}"))
                .andExpect(status().isBadRequest());

        org.mockito.Mockito.verifyNoInteractions(service);
    }

    @Test
    void verifiesSaudiMobileLogin() throws Exception {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(clientIpResolver.resolve(org.mockito.ArgumentMatchers.any())).thenReturn("127.0.0.1");
        when(service.verify(id, "123456")).thenReturn(
                new CustomerLoginResponse(userId, UUID.randomUUID(), UUID.randomUUID(), false));

        mockMvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"verificationId\":\"" + id + "\",\"otp\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.otp").doesNotExist());
        verify(service).verify(id, "123456");
        verify(rateLimits).mobileVerify(id, "127.0.0.1");
    }

    @Test
    void rejectsMalformedOtp() throws Exception {
        mockMvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"verificationId\":\"" + UUID.randomUUID() + "\",\"otp\":\"12ab\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMissingVerificationIdWithoutCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"otp\":\"123456\"}"))
                .andExpect(status().isBadRequest());

        org.mockito.Mockito.verifyNoInteractions(service);
    }
}
