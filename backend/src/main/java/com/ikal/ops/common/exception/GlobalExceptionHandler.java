package com.ikal.ops.common.exception;

import com.ikal.ops.accounting.domain.InvoiceProblemException;
import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.api.FieldErrorDetail;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.i18n.MessageService;
import com.ikal.ops.common.logging.SensitiveLogSanitizer;
import com.ikal.ops.security.exception.CustomerLoginException;
import com.ikal.ops.security.exception.PasswordResetException;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Maps exceptions to the standard {@link ApiResponse} envelope (SKB §15.4).
 *
 * <p><strong>Update {@code GlobalExceptionHandler} to handle all SKB v3 exception types.</strong>
 * <p><strong>Add localized validation error responses.</strong>
 * <p><strong>Add localized access denied responses.</strong>
 * <p><strong>Add localized not-found-or-access-denied responses.</strong>
 * <p><strong>Add localized upload error responses.</strong>
 * <p><strong>Add localized rate-limit error responses.</strong>
 * <p><strong>Add localized integration error responses.</strong>
 *
 * <p><strong>Ensure production never returns stack traces.</strong> Client envelopes never include
 * stack frames, {@code Caused by}, or exception class dumps. Unexpected failures are logged
 * server-side only. Spring Boot {@code server.error.include-stacktrace} is {@code never} in
 * production (and by default in base config).
 *
 * <p><strong>Ensure production never returns SQL errors.</strong> Data-access failures ({@link
 * DataAccessException}, {@link SQLException}, {@link PersistenceException}) never put SQL text,
 * constraint names, table/column names, JDBC/PSQL messages, or vendor error codes into {@link
 * ApiError}. Clients receive catalog {@code internal.error} only; full detail is logged
 * server-side. Spring Boot {@code server.error.include-message} is {@code never} so default error
 * pages also omit SQL.
 *
 * <p><strong>Ensure production never returns token contents.</strong> Authentication and JWT
 * failures never put access tokens, refresh tokens, bearer strings, JWT compact serialization
 * ({@code eyJ…}), OTP values, or password-reset token values into {@link ApiError}. Authn maps to
 * catalog {@code security.authentication_failed}; unexpected paths use catalog {@code
 * internal.error}. Catalog auth messages may mention the word “token” as a concept but never the
 * secret value. Spring {@code server.error.include-message: never} also blocks default pages from
 * echoing token material.
 *
 * <p><strong>Ensure production never returns internal secret references.</strong> Client envelopes
 * never include secret-manager ARNs/paths, KMS key ARNs, raw passwords, DB connection strings with
 * credentials, API keys, private-key PEM material, cloud access-key ids, webhook signing secrets, or
 * {@code secrets/…} / env-var values. Catalog messages and localizers only — never exception text
 * that embeds those references. {@code server.error.include-message: never} also blocks default
 * error pages from echoing them.
 *
 * <p>SKB §15.4 requires handlers for:
 *
 * <ul>
 *   <li>validation errors
 *   <li>access denied
 *   <li>authentication failure
 *   <li>not found (including anti-enumeration not-found-or-access-denied)
 *   <li>business rule exception
 *   <li>integration exception
 *   <li>upload exception
 *   <li>rate limit exception
 *   <li>unexpected exception
 * </ul>
 *
 * <p>Also maps request-shape {@link IllegalArgumentException} to {@code request.invalid}. Error
 * responses always carry {@code meta.requestId}. Production handlers never expose stack traces,
 * SQL, tokens, or secrets in client messages.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    private final ValidationErrorLocalizer validationErrorLocalizer;
    private final AccessDeniedErrorLocalizer accessDeniedErrorLocalizer;
    private final NotFoundOrAccessDeniedErrorLocalizer notFoundOrAccessDeniedErrorLocalizer;
    private final UploadErrorLocalizer uploadErrorLocalizer;
    private final RateLimitErrorLocalizer rateLimitErrorLocalizer;
    private final IntegrationErrorLocalizer integrationErrorLocalizer;
    private final BusinessRuleErrorLocalizer businessRuleErrorLocalizer;
    private final MessageService messageService;

    public GlobalExceptionHandler(
            ValidationErrorLocalizer validationErrorLocalizer,
            AccessDeniedErrorLocalizer accessDeniedErrorLocalizer,
            NotFoundOrAccessDeniedErrorLocalizer notFoundOrAccessDeniedErrorLocalizer,
            UploadErrorLocalizer uploadErrorLocalizer,
            RateLimitErrorLocalizer rateLimitErrorLocalizer,
            IntegrationErrorLocalizer integrationErrorLocalizer,
            BusinessRuleErrorLocalizer businessRuleErrorLocalizer,
            MessageService messageService) {
        this.validationErrorLocalizer =
                Objects.requireNonNull(validationErrorLocalizer, "validationErrorLocalizer is required");
        this.accessDeniedErrorLocalizer =
                Objects.requireNonNull(accessDeniedErrorLocalizer, "accessDeniedErrorLocalizer is required");
        this.notFoundOrAccessDeniedErrorLocalizer = Objects.requireNonNull(
                notFoundOrAccessDeniedErrorLocalizer, "notFoundOrAccessDeniedErrorLocalizer is required");
        this.uploadErrorLocalizer =
                Objects.requireNonNull(uploadErrorLocalizer, "uploadErrorLocalizer is required");
        this.rateLimitErrorLocalizer =
                Objects.requireNonNull(rateLimitErrorLocalizer, "rateLimitErrorLocalizer is required");
        this.integrationErrorLocalizer =
                Objects.requireNonNull(integrationErrorLocalizer, "integrationErrorLocalizer is required");
        this.businessRuleErrorLocalizer =
                Objects.requireNonNull(businessRuleErrorLocalizer, "businessRuleErrorLocalizer is required");
        this.messageService = Objects.requireNonNull(messageService, "messageService is required");
    }

    /**
     * Bean Validation failures on {@code @RequestBody} DTOs (SKB §15.4 — validation errors).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        List<FieldErrorDetail> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> validationErrorLocalizer.localizeFieldError(error, locale))
                .toList();
        return failure(HttpStatus.BAD_REQUEST, validationApiError(fieldErrors, locale), request);
    }

    /**
     * Constraint violations (method validation / programmatic) (SKB §15.4 — validation errors).
     */
    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        List<FieldErrorDetail> fieldErrors = exception.getConstraintViolations().stream()
                .map(violation -> validationErrorLocalizer.localizeConstraintViolation(
                        violation.getPropertyPath().toString(),
                        violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName(),
                        violation.getMessage(),
                        locale))
                .toList();
        return failure(HttpStatus.BAD_REQUEST, validationApiError(fieldErrors, locale), request);
    }

    /**
     * Authentication failure (SKB §15.4 — authentication failure).
     *
     * <p>Maps Spring Security {@link AuthenticationException} (and subclasses such as invalid
     * bearer token) to a safe 401 envelope.
     *
     * <p><strong>Ensure production never returns token contents.</strong> Uses catalog {@code
     * security.authentication_failed} only — never the exception message (may contain Bearer/JWT
     * material), never raw credentials, OTP values, or reset tokens.
     */
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ApiResponse<Void>> handleAuthentication(
            AuthenticationException exception, HttpServletRequest request) {
        return safeAuthenticationFailed(request);
    }

    @ExceptionHandler(CustomerLoginException.class)
    ResponseEntity<ApiResponse<Void>> handleCustomerLogin(
            CustomerLoginException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.UNAUTHORIZED, catalogApiError(exception.errorCode(), locale), request);
    }

    @ExceptionHandler(PasswordResetException.class)
    ResponseEntity<ApiResponse<Void>> handlePasswordReset(
            PasswordResetException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        HttpStatus status = ErrorCodes.PASSWORD_RESET_USED.equals(exception.errorCode())
                ? HttpStatus.CONFLICT
                : HttpStatus.UNAUTHORIZED;
        return failure(status, catalogApiError(exception.errorCode(), locale), request);
    }

    /**
     * JWT parsing/validation failures that are not wrapped as {@link AuthenticationException}.
     *
     * <p><strong>Ensure production never returns token contents.</strong> Compact JWTs and parse
     * diagnostics stay off the client envelope.
     */
    @ExceptionHandler(JwtException.class)
    ResponseEntity<ApiResponse<Void>> handleJwtException(JwtException exception, HttpServletRequest request) {
        return safeAuthenticationFailed(request);
    }

    /**
     * Authorization failures (permission / scope denied) (SKB §15.4 — access denied).
     */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.FORBIDDEN, accessDeniedErrorLocalizer.toApiError(locale), request);
    }

    /**
     * Scoped resource not visible / preferred not-found outcome (SKB §15.4 — not found).
     *
     * <p>Uses anti-enumeration not-found-or-access-denied so clients cannot distinguish missing vs
     * unauthorized for scoped resources.
     */
    @ExceptionHandler(NotFoundOrAccessDeniedException.class)
    ResponseEntity<ApiResponse<Void>> handleNotFoundOrAccessDenied(
            NotFoundOrAccessDeniedException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(
                HttpStatus.NOT_FOUND,
                notFoundOrAccessDeniedErrorLocalizer.toApiError(exception, locale),
                request);
    }

    @ExceptionHandler(ResourceConflictException.class)
    ResponseEntity<ApiResponse<Void>> handleResourceConflict(
            ResourceConflictException exception, HttpServletRequest request) {
        return failure(
                HttpStatus.CONFLICT,
                catalogApiError(ErrorCodes.RESOURCE_CONFLICT, resolveLocaleObject(request)),
                request);
    }

    /**
     * Domain invariant or business-rule violation (SKB §15.4 — business rule exception).
     */
    @ExceptionHandler(BusinessRuleException.class)
    ResponseEntity<ApiResponse<Void>> handleBusinessRule(
            BusinessRuleException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(
                HttpStatus.UNPROCESSABLE_ENTITY,
                businessRuleErrorLocalizer.toApiError(exception, locale),
                request);
    }

    @ExceptionHandler(InvoiceProblemException.class)
    ResponseEntity<ApiResponse<Void>> handleInvoiceProblem(
            InvoiceProblemException exception, HttpServletRequest request) {
        return failure(
                exception.status(),
                ApiError.of(exception.code(), exception.messageEn(), exception.messageAr()),
                request);
    }

    /** Maps only known public-registration uniqueness constraints; no SQL detail is exposed. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiResponse<Void>> handleDataIntegrity(
            DataIntegrityViolationException exception, HttpServletRequest request) {
        if (hasCauseMessage(
                exception, "uq_menu_item_prices_active_context_validity")) {
            return failure(
                    HttpStatus.CONFLICT,
                    catalogApiError(ErrorCodes.RESOURCE_CONFLICT, resolveLocaleObject(request)),
                    request);
        }
        BusinessRuleException conflict = registrationConflict(exception);
        if (conflict == null) {
            return safeInternalError("Data integrity error", exception, request);
        }
        return failure(
                HttpStatus.UNPROCESSABLE_ENTITY,
                businessRuleErrorLocalizer.toApiError(conflict, resolveLocaleObject(request)),
                request);
    }

    private static boolean hasCauseMessage(Throwable exception, String marker) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause.getMessage() != null && cause.getMessage().contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static BusinessRuleException registrationConflict(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message == null) continue;
            if (message.contains("uq_delivery_courier_code")) {
                return BusinessRuleException.duplicateCarrierCode();
            }
            if (message.contains("uq_delivery_carrier_whatsapp")) {
                return BusinessRuleException.duplicateCarrierWhatsapp();
            }
            if (message.contains("uq_delivery_courier_employee")) {
                return BusinessRuleException.duplicateCarrierEmployee();
            }
            if (message.contains("uq_delivery_courier_user")) {
                return BusinessRuleException.duplicateCarrierUser();
            }
            if (message.contains("uq_app_users_active_customer_display_name_ci")) {
                return BusinessRuleException.duplicateUsername();
            }
            if (message.contains("uq_app_users_active_customer_phone")) {
                return BusinessRuleException.duplicatePhone();
            }
            if (message.contains("uq_app_users_active_email_ci")) {
                return BusinessRuleException.duplicateEmail();
            }
        }
        return null;
    }

    /**
     * Downstream provider / integration failure (SKB §15.4 — integration exception).
     */
    @ExceptionHandler(IntegrationException.class)
    ResponseEntity<ApiResponse<Void>> handleIntegration(
            IntegrationException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(
                HttpStatus.BAD_GATEWAY, integrationErrorLocalizer.toApiError(exception, locale), request);
    }

    /**
     * File upload validation, scan, storage, or completion failure (SKB §15.4 — upload exception).
     */
    @ExceptionHandler(UploadException.class)
    ResponseEntity<ApiResponse<Void>> handleUpload(UploadException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.BAD_REQUEST, uploadErrorLocalizer.toApiError(exception, locale), request);
    }

    /**
     * Client exceeded a rate limit (SKB §15.4 — rate limit exception).
     */
    @ExceptionHandler(RateLimitException.class)
    ResponseEntity<ApiResponse<Void>> handleRateLimit(RateLimitException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(
                HttpStatus.TOO_MANY_REQUESTS, rateLimitErrorLocalizer.toApiError(exception, locale), request);
    }

    /**
     * Malformed / illegal request arguments (safe catalog message only).
     *
     * <p><strong>Ensure production never returns internal secret references.</strong> Never echoes
     * the exception message (may embed secret paths, passwords, or key material).
     */
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiResponse<Void>> handleIllegalArgument(
            IllegalArgumentException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.BAD_REQUEST, catalogApiError(ErrorCodes.REQUEST_INVALID, locale), request);
    }

    @ExceptionHandler(OptimisticLockException.class)
    ResponseEntity<ApiResponse<Void>> handleOptimisticConflict(
            OptimisticLockException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(
                HttpStatus.CONFLICT,
                catalogApiError(ErrorCodes.RESOURCE_CONFLICT, locale),
                request);
    }

    @ExceptionHandler({RequestBodyTooLargeException.class, MaxUploadSizeExceededException.class})
    ResponseEntity<ApiResponse<Void>> handleRequestBodyTooLarge(
            Exception exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.PAYLOAD_TOO_LARGE,
                catalogApiError(ErrorCodes.REQUEST_BODY_TOO_LARGE, locale), request);
    }

    /**
     * Request parsing and binding failures. Parser/type diagnostics can contain submitted values,
     * Java class names, or JSON fragments, so only the stable catalog message is returned.
     */
    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class
    })
    ResponseEntity<ApiResponse<Void>> handleInvalidRequest(Exception exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.BAD_REQUEST, catalogApiError(ErrorCodes.REQUEST_INVALID, locale), request);
    }

    /** Returns the original protocol status without exposing Spring's route diagnostics. */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.METHOD_NOT_ALLOWED, catalogApiError(ErrorCodes.REQUEST_INVALID, locale), request);
    }

    /** Returns 415 without echoing the rejected content type or converter details. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiResponse<Void>> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.UNSUPPORTED_MEDIA_TYPE, catalogApiError(ErrorCodes.REQUEST_INVALID, locale), request);
    }

    /** Keeps unmapped resource errors inside the standard safe API envelope. */
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiResponse<Void>> handleNoResourceFound(
            NoResourceFoundException exception, HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(HttpStatus.NOT_FOUND, catalogApiError(ErrorCodes.RESOURCE_NOT_FOUND, locale), request);
    }

    /**
     * Data-access / SQL / persistence failures (SKB §15.2 — never return SQL errors).
     *
     * <p><strong>Ensure production never returns SQL errors.</strong> Logs only the operation label,
     * request id, and exception type. Throwable text is excluded because SQL errors can also embed
     * credentials. The client only receives catalog
     * {@code internal.error} — never raw exception text, SQL, table/column names, or constraint
     * details.
     */
    @ExceptionHandler({DataAccessException.class, SQLException.class, PersistenceException.class})
    ResponseEntity<ApiResponse<Void>> handleDataAccess(Exception exception, HttpServletRequest request) {
        return safeInternalError("Data access error", exception, request);
    }

    /**
     * Unexpected server error (SKB §15.4 — unexpected exception).
     *
     * <p><strong>Ensure production never returns stack traces.</strong> Logs only a redacted
     * operation label, request id, and exception type; exception messages and stack traces are not
     * logged because they can contain credentials. The client receives a catalog {@code
     * internal.error} message.
     *
     * <p><strong>Ensure production never returns SQL errors.</strong> Wrapped or untranslated
     * database failures that do not match the dedicated data-access handlers still use this path
     * and never echo SQL to the client.
     *
     * <p><strong>Ensure production never returns token contents.</strong> If exception text embeds
     * JWT/bearer/refresh/OTP material, the client still receives only catalog {@code
     * internal.error}.
     *
     * <p><strong>Ensure production never returns internal secret references.</strong> Exception
     * text that embeds secret ARNs, passwords, API keys, PEM private keys, or connection strings
     * never reaches the client body.
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception, HttpServletRequest request) {
        return safeInternalError("Unexpected server error", exception, request);
    }

    /**
     * Catalog-only 401 for authentication / JWT failures (never echo token contents or secret
     * references).
     */
    private ResponseEntity<ApiResponse<Void>> safeAuthenticationFailed(HttpServletRequest request) {
        Locale locale = resolveLocaleObject(request);
        return failure(
                HttpStatus.UNAUTHORIZED, catalogApiError(ErrorCodes.AUTHENTICATION_FAILED, locale), request);
    }

    /**
     * Logs safe exception metadata and returns a catalog-only {@code internal.error} envelope.
     *
     * <p><strong>Ensure production never returns internal secret references.</strong>
     */
    private ResponseEntity<ApiResponse<Void>> safeInternalError(
            String logMessage, Exception exception, HttpServletRequest request) {
        UUID requestId = resolveRequestId(request);
        log.error("{} [requestId={}, exceptionType={}]",
                SensitiveLogSanitizer.redactAuthenticationSecrets(logMessage),
                requestId,
                exception.getClass().getName());
        Locale locale = resolveLocaleObject(request);
        return failure(
                HttpStatus.INTERNAL_SERVER_ERROR, catalogApiError(ErrorCodes.INTERNAL_ERROR, locale), request);
    }

    private ApiError validationApiError(List<FieldErrorDetail> fieldErrors, Locale locale) {
        String message = validationErrorLocalizer.validationFailedMessage(locale);
        String messageAr = validationErrorLocalizer.validationFailedMessageAr();
        return new ApiError(ErrorCodes.VALIDATION_FAILED, message, messageAr, List.of(), fieldErrors);
    }

    /**
     * Builds a bilingual {@link ApiError} from a standard {@link ErrorCodes} entry.
     */
    private ApiError catalogApiError(String errorCode, Locale locale) {
        String messageKey = ErrorCodes.messageKey(errorCode);
        Locale effective = locale == null ? MessageService.DEFAULT_LOCALE : locale;
        return new ApiError(
                errorCode,
                messageService.getMessage(messageKey, effective),
                messageService.getMessage(messageKey, ARABIC),
                List.of());
    }

    private ResponseEntity<ApiResponse<Void>> failure(HttpStatus status, ApiError error, HttpServletRequest request) {
        // Ensure request ID is included in every response meta; direction always set (SKB §15.1 / §8.8).
        return ResponseEntity.status(status)
                .body(ApiResponse.failure(error, resolveRequestId(request), resolveLocale(request)));
    }

    /**
     * Resolves the request id for error response meta so every envelope includes {@code requestId}.
     * Prefers {@link RequestContext} (set by {@link RequestContextFilter}), then
     * {@code X-Request-Id}, then generates a UUID.
     */
    private UUID resolveRequestId(HttpServletRequest request) {
        return RequestContextHolder.get()
                .map(RequestContext::requestId)
                .orElseGet(() -> resolveRequestIdFromHeader(request));
    }

    private UUID resolveRequestIdFromHeader(HttpServletRequest request) {
        String requestId = request.getHeader(RequestContextFilter.REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            return UUID.randomUUID();
        }
        try {
            return UUID.fromString(requestId.trim());
        } catch (IllegalArgumentException ignored) {
            return UUID.randomUUID();
        }
    }

    private String resolveLocale(HttpServletRequest request) {
        return RequestContextHolder.get()
                .map(RequestContext::locale)
                .orElseGet(() -> resolveLocaleFromHeader(request));
    }

    private Locale resolveLocaleObject(HttpServletRequest request) {
        String tag = resolveLocale(request);
        if (tag == null || tag.isBlank()) {
            return MessageService.DEFAULT_LOCALE;
        }
        return Locale.forLanguageTag(tag.trim().replace('_', '-'));
    }

    private String resolveLocaleFromHeader(HttpServletRequest request) {
        String languageHeader = request.getHeader(RequestContextFilter.ACCEPT_LANGUAGE_HEADER);
        if (languageHeader == null || languageHeader.isBlank()) {
            return ApiMeta.DEFAULT_LOCALE;
        }
        return languageHeader.split(",")[0].split(";")[0].trim();
    }
}
