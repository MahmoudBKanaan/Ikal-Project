package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.api.FieldErrorDetail;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.validation.FieldError;

/**
 * Builds localized validation error text for API responses (SKB §8.4, §15.2, §15.4, §15.6).
 *
 * <p><strong>Add localized validation error responses.</strong>
 *
 * <p>Uses {@link MessageService} so top-level and field-level messages honor Accept-Language, with
 * English fallback when Arabic (or other non-English) catalog text is missing.
 */
@Component
public class ValidationErrorLocalizer {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    /**
     * Maps common Spring / Jakarta constraint codes to application catalog keys.
     *
     * <p>Custom project constraints use their message template keys when present on the field
     * error; otherwise these aliases apply.
     */
    private static final Map<String, String> CONSTRAINT_CODE_TO_MESSAGE_KEY = Map.ofEntries(
            Map.entry("NotBlank", MessageCatalog.VALIDATION_REQUIRED),
            Map.entry("NotEmpty", MessageCatalog.VALIDATION_REQUIRED),
            Map.entry("NotNull", MessageCatalog.VALIDATION_REQUIRED),
            Map.entry("Email", MessageCatalog.VALIDATION_EMAIL),
            Map.entry("Positive", "validation.positive"),
            Map.entry("PositiveOrZero", "validation.non_negative"),
            Map.entry("NoControlCharacters", "validation.no_control_characters"),
            Map.entry("ArabicSafeText", "validation.arabic_safe_text"),
            Map.entry("CodePointLength", "validation.code_point_length"));

    private final MessageService messageService;

    public ValidationErrorLocalizer(MessageService messageService) {
        this.messageService = Objects.requireNonNull(messageService, "messageService is required");
    }

    /**
     * Localized top-level validation failed message for the request locale.
     */
    public String validationFailedMessage(Locale locale) {
        return messageService.getMessage(ErrorCodes.messageKey(ErrorCodes.VALIDATION_FAILED), locale);
    }

    /**
     * Arabic top-level validation failed message (always populated for {@code ApiError.messageAr}).
     */
    public String validationFailedMessageAr() {
        return messageService.getMessage(ErrorCodes.messageKey(ErrorCodes.VALIDATION_FAILED), ARABIC);
    }

    /**
     * Localizes a Spring MVC {@link FieldError} for the response locale.
     */
    public FieldErrorDetail localizeFieldError(FieldError fieldError, Locale locale) {
        Objects.requireNonNull(fieldError, "fieldError is required");
        String code = fieldError.getCode() == null ? "invalid" : fieldError.getCode();
        String message = resolveFieldMessage(code, fieldError.getDefaultMessage(), locale);
        return new FieldErrorDetail(fieldError.getField(), code, message, fieldError.getRejectedValue());
    }

    /**
     * Localizes a Jakarta {@link jakarta.validation.ConstraintViolation} style path/code/message.
     */
    public FieldErrorDetail localizeConstraintViolation(
            String propertyPath, String constraintSimpleName, String defaultMessage, Locale locale) {
        String field = propertyPath == null || propertyPath.isBlank() ? "value" : propertyPath;
        String code = constraintSimpleName == null || constraintSimpleName.isBlank() ? "invalid" : constraintSimpleName;
        String message = resolveFieldMessage(code, defaultMessage, locale);
        return FieldErrorDetail.of(field, code, message);
    }

    /**
     * Resolves field message: catalog key for known constraints → else default message → else
     * generic invalid field text.
     */
    String resolveFieldMessage(String constraintCode, String defaultMessage, Locale locale) {
        Locale effective = locale == null ? MessageService.DEFAULT_LOCALE : locale;

        // Prefer project ValidationMessages template codes when the default message is already a key.
        if (defaultMessage != null
                && (defaultMessage.startsWith("validation.")
                        || defaultMessage.startsWith("jakarta.validation."))) {
            String fromKey = messageService.getMessage(defaultMessage, effective);
            if (!fromKey.equals(defaultMessage)) {
                return fromKey;
            }
        }

        String mappedKey = CONSTRAINT_CODE_TO_MESSAGE_KEY.get(constraintCode);
        if (mappedKey != null) {
            String localized = messageService.getMessage(mappedKey, effective);
            if (!localized.equals(mappedKey)) {
                return localized;
            }
        }

        if (defaultMessage != null && !defaultMessage.isBlank()) {
            return defaultMessage;
        }

        return messageService.getMessage(MessageCatalog.ERROR_FIELD_INVALID, effective);
    }
}
