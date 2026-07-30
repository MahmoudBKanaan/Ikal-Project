package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Builds localized access-denied error text for API responses (SKB §8.4, §9.3, §15.2, §15.4, §15.6).
 *
 * <p><strong>Add localized access denied responses.</strong>
 *
 * <p>Uses {@link MessageService} so {@code error.message} honors Accept-Language, with English
 * fallback when Arabic text is missing. {@code error.messageAr} is always the Arabic catalog text.
 */
@Component
public class AccessDeniedErrorLocalizer {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    private final MessageService messageService;

    public AccessDeniedErrorLocalizer(MessageService messageService) {
        this.messageService = Objects.requireNonNull(messageService, "messageService is required");
    }

    /**
     * Localized access-denied message for the request locale.
     */
    public String accessDeniedMessage(Locale locale) {
        return messageService.getMessage(ErrorCodes.messageKey(ErrorCodes.SECURITY_ACCESS_DENIED), locale);
    }

    /**
     * Arabic access-denied message for {@link ApiError#messageAr()}.
     */
    public String accessDeniedMessageAr() {
        return messageService.getMessage(ErrorCodes.messageKey(ErrorCodes.SECURITY_ACCESS_DENIED), ARABIC);
    }

    /**
     * Permission-specific denial (when a finer-grained code is appropriate).
     */
    public String permissionDeniedMessage(Locale locale) {
        return messageService.getMessage(MessageCatalog.SECURITY_PERMISSION_DENIED, locale);
    }

    /**
     * Scope-specific denial (when a finer-grained code is appropriate).
     */
    public String scopeDeniedMessage(Locale locale) {
        return messageService.getMessage(MessageCatalog.SECURITY_SCOPE_DENIED, locale);
    }

    /**
     * Standard access-denied {@link ApiError} for Spring {@code AccessDeniedException}.
     */
    public ApiError toApiError(Locale locale) {
        return new ApiError(
                ErrorCodes.SECURITY_ACCESS_DENIED,
                accessDeniedMessage(locale),
                accessDeniedMessageAr(),
                List.of());
    }
}
