package com.ikal.ops.security.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.security.dto.PasswordResetRequestResponse;
import com.ikal.ops.security.dto.PasswordResetConfirmResponse;
import com.ikal.ops.security.service.PasswordResetConfirmService;
import com.ikal.ops.security.service.PasswordResetRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class PasswordResetControllerTest {
    @Mock private PasswordResetRequestService service;
    @Mock private ClientIpResolver clientIpResolver;
    @Mock private PasswordResetConfirmService confirmService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new PasswordResetController(service, clientIpResolver, confirmService)).build();
    }

    @Test
    void acceptsRequestWithoutReturningResetToken() throws Exception {
        when(clientIpResolver.resolve(org.mockito.ArgumentMatchers.any())).thenReturn("127.0.0.1");
        when(service.request("user@example.com", "127.0.0.1"))
                .thenReturn(PasswordResetRequestResponse.acceptedResponse());

        mockMvc.perform(post("/api/v1/auth/password-reset/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.accepted").value(true))
                .andExpect(jsonPath("$.data.token").doesNotExist())
                .andExpect(jsonPath("$.data.resetToken").doesNotExist());
        verify(service).request("user@example.com", "127.0.0.1");
    }

    @Test
    void rejectsMalformedEmail() throws Exception {
        mockMvc.perform(post("/api/v1/auth/password-reset/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsOversizedEmailWithoutCallingService() throws Exception {
        String oversizedEmail = "x".repeat(250) + "@a.com";
        mockMvc.perform(post("/api/v1/auth/password-reset/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + oversizedEmail + "\"}"))
                .andExpect(status().isBadRequest());

        org.mockito.Mockito.verifyNoInteractions(service);
    }

    @Test
    void confirmsResetWithoutReturningTokenOrPassword() throws Exception {
        when(confirmService.confirm("user@example.com", "raw-reset-token", "new secure password"))
                .thenReturn(new PasswordResetConfirmResponse(true));

        mockMvc.perform(post("/api/v1/auth/password-reset/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"token\":\"raw-reset-token\",\"newPassword\":\"new secure password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.confirmed").value(true))
                .andExpect(jsonPath("$.data.token").doesNotExist())
                .andExpect(jsonPath("$.data.newPassword").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
        verify(confirmService).confirm("user@example.com", "raw-reset-token", "new secure password");
    }

    @Test
    void rejectsWeakReplacementPassword() throws Exception {
        mockMvc.perform(post("/api/v1/auth/password-reset/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"token\":\"raw-reset-token\",\"newPassword\":\"short\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsOversizedResetTokenWithoutCallingConfirmService() throws Exception {
        mockMvc.perform(post("/api/v1/auth/password-reset/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"token\":\"" + "x".repeat(513)
                                + "\",\"newPassword\":\"new secure password\"}"))
                .andExpect(status().isBadRequest());

        org.mockito.Mockito.verifyNoInteractions(confirmService);
    }
}
