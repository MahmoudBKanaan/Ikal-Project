package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.api.FieldErrorDetail;
import com.ikal.ops.common.i18n.MessageService;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Builds localized business-rule error text for API responses (SKB §8.4, §15.2, §15.4, §15.6).
 *
 * <p>Supports {@link BusinessRuleException} mapping in {@link GlobalExceptionHandler}. Uses {@link
 * MessageService} so {@code error.message} honors Accept-Language, with English fallback when
 * Arabic text is missing. {@code error.messageAr} is always the Arabic catalog text for the same
 * message key. The stable API code remains {@link ErrorCodes#BUSINESS_RULE_VIOLATION}.
 */
@Component
public class BusinessRuleErrorLocalizer {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    /** Generic catalog key (also {@link ErrorCodes#messageKey} for the standard API code). */
    public static final String GENERIC_MESSAGE_KEY = ErrorCodes.messageKey(ErrorCodes.BUSINESS_RULE_VIOLATION);

    private final MessageService messageService;

    public BusinessRuleErrorLocalizer(MessageService messageService) {
        this.messageService = Objects.requireNonNull(messageService, "messageService is required");
    }

    /**
     * Localized generic business-rule message for the request locale.
     */
    public String businessRuleViolationMessage(Locale locale) {
        return resolveMessage(GENERIC_MESSAGE_KEY, locale);
    }

    /**
     * Arabic generic business-rule message for {@link ApiError#messageAr()}.
     */
    public String businessRuleViolationMessageAr() {
        return resolveMessage(GENERIC_MESSAGE_KEY, ARABIC);
    }

    /**
     * Localized message for a catalog key, falling back to the generic business-rule message when
     * the key is missing.
     */
    public String messageForKey(String messageKey, Locale locale) {
        return resolveMessage(messageKey == null || messageKey.isBlank() ? GENERIC_MESSAGE_KEY : messageKey, locale);
    }

    public String messageArForKey(String messageKey) {
        return messageForKey(messageKey, ARABIC);
    }

    /**
     * Localized message for a known {@link BusinessRuleException.BusinessRuleViolation}.
     */
    public String messageForViolation(BusinessRuleException.BusinessRuleViolation violation, Locale locale) {
        Objects.requireNonNull(violation, "violation is required");
        return resolveMessage(violation.messageKey(), locale);
    }

    /**
     * Builds {@link ApiError} from a {@link BusinessRuleException}.
     */
    public ApiError toApiError(BusinessRuleException exception, Locale locale) {
        Objects.requireNonNull(exception, "exception is required");
        String key = exception.resolvedMessageKey();
        String code = "business.delivery.not_available".equals(key)
                ? ErrorCodes.DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE
                : ErrorCodes.BUSINESS_RULE_VIOLATION;
        String message = resolveMessage(key, locale);
        List<FieldErrorDetail> fieldErrors = exception.field()
                .map(field -> List.of(FieldErrorDetail.of(field, "AlreadyUsed", message)))
                .orElseGet(List::of);
        return new ApiError(
                code,
                message,
                resolveMessage(key, ARABIC),
                List.of(),
                fieldErrors);
    }

    /**
     * Generic business-rule-violation {@link ApiError}.
     */
    public ApiError toApiError(Locale locale) {
        return new ApiError(
                ErrorCodes.BUSINESS_RULE_VIOLATION,
                businessRuleViolationMessage(locale),
                businessRuleViolationMessageAr(),
                List.of());
    }

    /**
     * Violation-specific {@link ApiError} (stable code still {@code business.rule_violation}).
     */
    public ApiError toApiError(BusinessRuleException.BusinessRuleViolation violation, Locale locale) {
        Objects.requireNonNull(violation, "violation is required");
        String key = violation.messageKey();
        return new ApiError(
                ErrorCodes.BUSINESS_RULE_VIOLATION,
                resolveMessage(key, locale),
                resolveMessage(key, ARABIC),
                List.of());
    }

    /**
     * Resolves {@code key} for {@code locale}; if the specific key is missing (service returns the
     * key itself), falls back to the generic business-rule catalog entry.
     */
    String resolveMessage(String key, Locale locale) {
        String effectiveKey = key == null || key.isBlank() ? GENERIC_MESSAGE_KEY : key;
        Locale effective = locale == null ? MessageService.DEFAULT_LOCALE : locale;
        String resolved = messageService.getMessage(effectiveKey, effective);
        if (!resolved.equals(effectiveKey) || effectiveKey.equals(GENERIC_MESSAGE_KEY)) {
            return resolved;
        }
        // Specific business key missing — use generic safe message.
        return messageService.getMessage(GENERIC_MESSAGE_KEY, effective);
    }
}
