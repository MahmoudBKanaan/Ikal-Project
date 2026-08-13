package com.ikal.ops.security.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.service.AuthService;
import com.ikal.ops.security.service.BrowserSessionService;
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
class AuthControllerTest {

    @Mock private AuthService authService;
    @Mock private ClientIpResolver clientIpResolver;
    @Mock private LoginEndpointRateLimits rateLimits;
    @Mock private BrowserSessionService browserSessionService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthController(
                        authService, clientIpResolver, rateLimits, browserSessionService))
                .build();
        objectMapper = new ObjectMapper();
        org.mockito.Mockito.lenient().when(clientIpResolver.resolve(any())).thenReturn("127.0.0.1");
    }

    @Test
    void logsInWithEmailAndPasswordWithoutReturningCredentialMaterial() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(authService.login(any())).thenReturn(new EmailPasswordLoginResponse(
                userId, companyId, UserType.INTERNAL, true, true));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginJson(
                                "user@example.com", "correct password"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.ikalCompanyId").value(companyId.toString()))
                .andExpect(jsonPath("$.data.userType").value("INTERNAL"))
                .andExpect(jsonPath("$.data.mfaRequired").value(true))
                .andExpect(jsonPath("$.data.passwordResetRequired").value(true))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        verify(authService).login(any());
        verify(rateLimits).internalLogin("user@example.com", "127.0.0.1");
        verify(browserSessionService).establishAfterLogin(any(), any());
    }

    @Test
    void logsInActiveCustomerWithoutReturningCredentialMaterial() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(authService.customerLogin(any())).thenReturn(
                new com.ikal.ops.security.dto.CustomerLoginResponse(
                        userId, customerId, companyId, false));

        mockMvc.perform(post("/api/v1/auth/customer/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"customer@example.com\",\"password\":\"correct password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.data.ikalCompanyId").value(companyId.toString()))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        verify(authService).customerLogin(any());
        verify(rateLimits).customerLogin("customer@example.com", "127.0.0.1");
        verify(browserSessionService).establishAfterCustomerLogin(any(), any());
    }

    @Test
    void rejectsMalformedLoginRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registersCustomerWithoutAcceptingPrivilegeFields() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(authService.register(any())).thenReturn(
                new com.ikal.ops.security.dto.EmailPasswordRegistrationResponse(
                        userId,
                        customerId,
                        UserType.CUSTOMER,
                        com.ikal.ops.customer.domain.CustomerStatus.PENDING_VERIFICATION,
                        true));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"new@example.com","password":"long password 123",
                                 "displayName":"New Customer","phone":"+966500000000",
                                 "consentAccepted":true,"userType":"SYSTEM","role":"CEO"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.data.userType").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.customerStatus").value("PENDING_VERIFICATION"))
                .andExpect(jsonPath("$.data.emailVerificationRequired").value(true))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        verify(authService).register(any());
    }

    @Test
    void rejectsWeakRegistrationPassword() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@example.com\",\"password\":\"short\",\"displayName\":\"Name\",\"phone\":\"+966500000000\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsCustomerRegistrationWithoutPhone() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@example.com\",\"password\":\"long password 123\",\"displayName\":\"Name\"}"))
                .andExpect(status().isBadRequest());
    }

    private record LoginJson(String email, String password) {
    }
}
