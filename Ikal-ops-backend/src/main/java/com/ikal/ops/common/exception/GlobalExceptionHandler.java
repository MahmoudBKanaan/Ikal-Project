package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.api.FieldErrorDetail;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String REQUEST_ID_HEADER = "X-Request-Id";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        List<FieldErrorDetail> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> FieldErrorDetail.of(
                        error.getField(),
                        error.getCode() == null ? "invalid" : error.getCode(),
                        error.getDefaultMessage() == null ? "Invalid field value" : error.getDefaultMessage()))
                .toList();
        ApiError error = new ApiError(
                ErrorCodes.VALIDATION_FAILED,
                "Validation failed",
                "Validation failed AR",
                List.of(),
                fieldErrors);

        return failure(HttpStatus.BAD_REQUEST, error, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request) {
        List<FieldErrorDetail> fieldErrors = exception.getConstraintViolations().stream()
                .map(violation -> FieldErrorDetail.of(
                        violation.getPropertyPath().toString(),
                        violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName(),
                        violation.getMessage()))
                .toList();
        ApiError error = new ApiError(
                ErrorCodes.VALIDATION_FAILED,
                "Validation failed",
                "Validation failed AR",
                List.of(),
                fieldErrors);

        return failure(HttpStatus.BAD_REQUEST, error, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException exception, HttpServletRequest request) {
        return failure(
                HttpStatus.FORBIDDEN,
                ApiError.of(ErrorCodes.SECURITY_ACCESS_DENIED, "Access denied", "Access denied AR"),
                request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException exception, HttpServletRequest request) {
        return failure(
                HttpStatus.BAD_REQUEST,
                ApiError.of(ErrorCodes.REQUEST_INVALID, exception.getMessage() == null ? "Invalid request" : exception.getMessage()),
                request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception, HttpServletRequest request) {
        return failure(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ApiError.of(ErrorCodes.INTERNAL_ERROR, "Unexpected server error"),
                request);
    }

    private ResponseEntity<ApiResponse<Void>> failure(HttpStatus status, ApiError error, HttpServletRequest request) {
        ApiMeta meta = new ApiMeta(resolveRequestId(request), Instant.now(), resolveLocale(request));
        return ResponseEntity.status(status).body(new ApiResponse<>(false, null, error, meta));
    }

    private UUID resolveRequestId(HttpServletRequest request) {
        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            return UUID.randomUUID();
        }
        try {
            return UUID.fromString(requestId);
        } catch (IllegalArgumentException ignored) {
            return UUID.randomUUID();
        }
    }

    private String resolveLocale(HttpServletRequest request) {
        String languageHeader = request.getHeader("Accept-Language");
        if (languageHeader == null || languageHeader.isBlank()) {
            return ApiMeta.DEFAULT_LOCALE;
        }
        return languageHeader.split(",")[0].split(";")[0];
    }
}
