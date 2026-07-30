package com.ikal.ops.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/** Writes one generic authentication response without exposing account or credential details. */
@Component
public class SafeAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");
    private final ObjectMapper objectMapper;
    private final MessageService messageService;

    public SafeAuthenticationEntryPoint(ObjectMapper objectMapper, MessageService messageService) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
        this.messageService = Objects.requireNonNull(messageService, "messageService is required");
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        Locale locale = request.getLocale() == null ? Locale.ENGLISH : request.getLocale();
        String code = ErrorCodes.AUTHENTICATION_FAILED;
        ApiError error = new ApiError(
                code,
                messageService.getMessage(ErrorCodes.messageKey(code), locale),
                messageService.getMessage(ErrorCodes.messageKey(code), ARABIC),
                List.of());
        ApiResponse<Void> body = ApiResponse.failure(error, requestId(request), locale.toLanguageTag());

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(java.nio.charset.StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), body);
    }

    private static UUID requestId(HttpServletRequest request) {
        String value = request.getHeader("X-Request-Id");
        if (value != null) {
            try {
                return UUID.fromString(value.trim());
            } catch (IllegalArgumentException ignored) {
                // Untrusted correlation headers must never break authentication error handling.
            }
        }
        return UUID.randomUUID();
    }
}
