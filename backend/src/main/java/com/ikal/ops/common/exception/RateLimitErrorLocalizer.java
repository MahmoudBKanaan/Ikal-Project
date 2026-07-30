package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageService;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Builds localized rate-limit error text for API responses (SKB §8.4, §9.2, §15.2, §15.4, §15.6).
 *
 * <p><strong>Add localized rate-limit error responses.</strong>
 *
 * <p>Uses {@link MessageService} so {@code error.message} honors Accept-Language, with English
 * fallback when Arabic text is missing. {@code error.messageAr} is always the Arabic catalog text
 * for the same message key. The stable API code remains {@link ErrorCodes#RATE_LIMIT_EXCEEDED}.
 */
@Component
public class RateLimitErrorLocalizer {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    /** Generic catalog key (also {@link ErrorCodes#messageKey} for the standard API code). */
    public static final String GENERIC_MESSAGE_KEY = ErrorCodes.messageKey(ErrorCodes.RATE_LIMIT_EXCEEDED);

    private final MessageService messageService;

    public RateLimitErrorLocalizer(MessageService messageService) {
        this.messageService = Objects.requireNonNull(messageService, "messageService is required");
    }

    /**
     * Localized generic rate-limit message for the request locale.
     */
    public String rateLimitExceededMessage(Locale locale) {
        return resolveMessage(GENERIC_MESSAGE_KEY, locale);
    }

    /**
     * Arabic generic rate-limit message for {@link ApiError#messageAr()}.
     */
    public String rateLimitExceededMessageAr() {
        return resolveMessage(GENERIC_MESSAGE_KEY, ARABIC);
    }

    /**
     * Localized message for a catalog key, falling back to the generic rate-limit message when the
     * key is missing.
     */
    public String messageForKey(String messageKey, Locale locale) {
        return resolveMessage(messageKey == null || messageKey.isBlank() ? GENERIC_MESSAGE_KEY : messageKey, locale);
    }

    public String messageArForKey(String messageKey) {
        return messageForKey(messageKey, ARABIC);
    }

    /**
     * Localized message for a known {@link RateLimitException.RateLimitCategory}.
     */
    public String messageForCategory(RateLimitException.RateLimitCategory category, Locale locale) {
        Objects.requireNonNull(category, "category is required");
        return resolveMessage(category.messageKey(), locale);
    }

    /**
     * Builds {@link ApiError} from a {@link RateLimitException}.
     */
    public ApiError toApiError(RateLimitException exception, Locale locale) {
        Objects.requireNonNull(exception, "exception is required");
        String key = exception.resolvedMessageKey();
        return new ApiError(
                ErrorCodes.RATE_LIMIT_EXCEEDED,
                resolveMessage(key, locale),
                resolveMessage(key, ARABIC),
                List.of());
    }

    /**
     * Generic rate-limit-exceeded {@link ApiError}.
     */
    public ApiError toApiError(Locale locale) {
        return new ApiError(
                ErrorCodes.RATE_LIMIT_EXCEEDED,
                rateLimitExceededMessage(locale),
                rateLimitExceededMessageAr(),
                List.of());
    }

    /**
     * Category-specific rate-limit {@link ApiError} (stable code still {@code rate_limit.exceeded}).
     */
    public ApiError toApiError(RateLimitException.RateLimitCategory category, Locale locale) {
        Objects.requireNonNull(category, "category is required");
        String key = category.messageKey();
        return new ApiError(
                ErrorCodes.RATE_LIMIT_EXCEEDED,
                resolveMessage(key, locale),
                resolveMessage(key, ARABIC),
                List.of());
    }

    /**
     * Resolves {@code key} for {@code locale}; if the specific key is missing (service returns the
     * key itself), falls back to the generic rate-limit catalog entry.
     */
    String resolveMessage(String key, Locale locale) {
        String effectiveKey = key == null || key.isBlank() ? GENERIC_MESSAGE_KEY : key;
        Locale effective = locale == null ? MessageService.DEFAULT_LOCALE : locale;
        String resolved = messageService.getMessage(effectiveKey, effective);
        if (!resolved.equals(effectiveKey) || effectiveKey.equals(GENERIC_MESSAGE_KEY)) {
            return resolved;
        }
        // Specific rate-limit key missing — use generic safe message.
        return messageService.getMessage(GENERIC_MESSAGE_KEY, effective);
    }
}
