package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageService;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Builds localized upload error text for API responses (SKB §8.4, §8.9, §15.2, §15.4, §15.6, §27).
 *
 * <p><strong>Add localized upload error responses.</strong>
 *
 * <p>Uses {@link MessageService} so {@code error.message} honors Accept-Language, with English
 * fallback when Arabic text is missing. {@code error.messageAr} is always the Arabic catalog text
 * for the same message key. The stable API code remains {@link ErrorCodes#UPLOAD_FAILED}.
 */
@Component
public class UploadErrorLocalizer {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    /** Generic catalog key (also {@link ErrorCodes#messageKey} for the standard API code). */
    public static final String GENERIC_MESSAGE_KEY = ErrorCodes.messageKey(ErrorCodes.UPLOAD_FAILED);

    private final MessageService messageService;

    public UploadErrorLocalizer(MessageService messageService) {
        this.messageService = Objects.requireNonNull(messageService, "messageService is required");
    }

    /**
     * Localized generic upload-failed message for the request locale.
     */
    public String uploadFailedMessage(Locale locale) {
        return resolveMessage(GENERIC_MESSAGE_KEY, locale);
    }

    /**
     * Arabic generic upload-failed message for {@link ApiError#messageAr()}.
     */
    public String uploadFailedMessageAr() {
        return resolveMessage(GENERIC_MESSAGE_KEY, ARABIC);
    }

    /**
     * Localized message for a catalog key, falling back to the generic upload message when the key
     * is missing.
     */
    public String messageForKey(String messageKey, Locale locale) {
        return resolveMessage(messageKey == null || messageKey.isBlank() ? GENERIC_MESSAGE_KEY : messageKey, locale);
    }

    public String messageArForKey(String messageKey) {
        return messageForKey(messageKey, ARABIC);
    }

    /**
     * Localized message for a known {@link UploadException.UploadFailureReason}.
     */
    public String messageForReason(UploadException.UploadFailureReason reason, Locale locale) {
        Objects.requireNonNull(reason, "reason is required");
        return resolveMessage(reason.messageKey(), locale);
    }

    /**
     * Builds {@link ApiError} from an {@link UploadException}.
     */
    public ApiError toApiError(UploadException exception, Locale locale) {
        Objects.requireNonNull(exception, "exception is required");
        String key = exception.resolvedMessageKey();
        return new ApiError(
                ErrorCodes.UPLOAD_FAILED,
                resolveMessage(key, locale),
                resolveMessage(key, ARABIC),
                List.of());
    }

    /**
     * Generic upload-failed {@link ApiError}.
     */
    public ApiError toApiError(Locale locale) {
        return new ApiError(
                ErrorCodes.UPLOAD_FAILED,
                uploadFailedMessage(locale),
                uploadFailedMessageAr(),
                List.of());
    }

    /**
     * Reason-specific upload {@link ApiError} (stable code still {@code upload.failed}).
     */
    public ApiError toApiError(UploadException.UploadFailureReason reason, Locale locale) {
        Objects.requireNonNull(reason, "reason is required");
        String key = reason.messageKey();
        return new ApiError(
                ErrorCodes.UPLOAD_FAILED,
                resolveMessage(key, locale),
                resolveMessage(key, ARABIC),
                List.of());
    }

    /**
     * Resolves {@code key} for {@code locale}; if the specific key is missing (service returns the
     * key itself), falls back to the generic upload catalog entry.
     */
    String resolveMessage(String key, Locale locale) {
        String effectiveKey = key == null || key.isBlank() ? GENERIC_MESSAGE_KEY : key;
        Locale effective = locale == null ? MessageService.DEFAULT_LOCALE : locale;
        String resolved = messageService.getMessage(effectiveKey, effective);
        if (!resolved.equals(effectiveKey) || effectiveKey.equals(GENERIC_MESSAGE_KEY)) {
            return resolved;
        }
        // Specific upload key missing — use generic safe message.
        return messageService.getMessage(GENERIC_MESSAGE_KEY, effective);
    }
}
