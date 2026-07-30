package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageService;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Builds localized not-found-or-access-denied error text (SKB §8.4, §9.3, §15.2, §15.4, §15.6).
 *
 * <p><strong>Add localized not-found-or-access-denied responses.</strong>
 *
 * <p>Prefer this response over separate “not found” vs “access denied” for scoped business reads so
 * clients cannot enumerate resources they cannot access.
 */
@Component
public class NotFoundOrAccessDeniedErrorLocalizer {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    /** Generic catalog key (also {@link ErrorCodes#messageKey} for the standard API code). */
    public static final String GENERIC_MESSAGE_KEY =
            ErrorCodes.messageKey(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED);

    private final MessageService messageService;

    public NotFoundOrAccessDeniedErrorLocalizer(MessageService messageService) {
        this.messageService = Objects.requireNonNull(messageService, "messageService is required");
    }

    /**
     * Resolves the catalog message key for a resource type token ({@code order} →
     * {@code order.not_found_or_access_denied}).
     */
    public static String messageKeyForResource(String resourceType) {
        if (resourceType == null || resourceType.isBlank()) {
            return GENERIC_MESSAGE_KEY;
        }
        String token = resourceType.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        return token + ".not_found_or_access_denied";
    }

    /**
     * Localized message for the request locale (generic catalog key).
     */
    public String message(Locale locale) {
        return resolveMessage(GENERIC_MESSAGE_KEY, locale);
    }

    /**
     * Arabic message for {@link ApiError#messageAr()} (generic key).
     */
    public String messageAr() {
        return resolveMessage(GENERIC_MESSAGE_KEY, ARABIC);
    }

    /**
     * Localized message for a domain resource type, falling back to the generic catalog text.
     */
    public String messageForResource(String resourceType, Locale locale) {
        return resolveMessage(messageKeyForResource(resourceType), locale);
    }

    public String messageArForResource(String resourceType) {
        return resolveMessage(messageKeyForResource(resourceType), ARABIC);
    }

    /**
     * Builds {@link ApiError} from a {@link NotFoundOrAccessDeniedException}.
     */
    public ApiError toApiError(NotFoundOrAccessDeniedException exception, Locale locale) {
        Objects.requireNonNull(exception, "exception is required");
        String key = exception.resolvedMessageKey();
        return new ApiError(
                ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED,
                resolveMessage(key, locale),
                resolveMessage(key, ARABIC),
                List.of());
    }

    /**
     * Generic not-found-or-access-denied {@link ApiError}.
     */
    public ApiError toApiError(Locale locale) {
        return new ApiError(
                ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED,
                message(locale),
                messageAr(),
                List.of());
    }

    /**
     * Resource-scoped not-found-or-access-denied {@link ApiError}.
     */
    public ApiError toApiErrorForResource(String resourceType, Locale locale) {
        String key = messageKeyForResource(resourceType);
        return new ApiError(
                ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED,
                resolveMessage(key, locale),
                resolveMessage(key, ARABIC),
                List.of());
    }

    /**
     * Resolves {@code key} for {@code locale}; if the domain key is missing (service returns the
     * key itself), falls back to the generic not-found-or-access-denied catalog entry.
     */
    String resolveMessage(String key, Locale locale) {
        Locale effective = locale == null ? MessageService.DEFAULT_LOCALE : locale;
        String resolved = messageService.getMessage(key, effective);
        if (!resolved.equals(key) || key.equals(GENERIC_MESSAGE_KEY)) {
            return resolved;
        }
        // Domain-specific key missing — use generic safe message.
        return messageService.getMessage(GENERIC_MESSAGE_KEY, effective);
    }
}
