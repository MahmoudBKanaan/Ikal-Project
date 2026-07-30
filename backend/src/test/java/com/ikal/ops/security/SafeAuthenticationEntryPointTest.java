package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;

class SafeAuthenticationEntryPointTest {

    @Test
    void neverExposesAccountIdentityCredentialsOrUnderlyingExceptionMessage() throws Exception {
        MessageService messages = org.mockito.Mockito.mock(MessageService.class);
        when(messages.getMessage("error.security.authentication_failed", Locale.ENGLISH))
                .thenReturn("Authentication failed.");
        when(messages.getMessage("error.security.authentication_failed", Locale.forLanguageTag("ar")))
                .thenReturn("Authentication failed.");
        SafeAuthenticationEntryPoint entryPoint = new SafeAuthenticationEntryPoint(
                new ObjectMapper().findAndRegisterModules(), messages);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addPreferredLocale(Locale.ENGLISH);
        MockHttpServletResponse response = new MockHttpServletResponse();
        String sensitiveDetail = "No account for person@example.com using Bearer secret-token";

        entryPoint.commence(request, response, new BadCredentialsException(sensitiveDetail));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString())
                .contains("security.authentication_failed")
                .contains("Authentication failed.")
                .doesNotContain("person@example.com")
                .doesNotContain("secret-token")
                .doesNotContain("No account");
    }

    @Test
    void malformedRequestIdCannotChangeSafeAuthenticationResponse() throws Exception {
        MessageService messages = org.mockito.Mockito.mock(MessageService.class);
        when(messages.getMessage(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(Locale.class)))
                .thenReturn("Authentication failed.");
        SafeAuthenticationEntryPoint entryPoint = new SafeAuthenticationEntryPoint(
                new ObjectMapper().findAndRegisterModules(), messages);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Request-Id", "not-a-uuid");
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(request, response, new BadCredentialsException("user does not exist"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString())
                .contains("security.authentication_failed")
                .doesNotContain("user does not exist");
    }
}
