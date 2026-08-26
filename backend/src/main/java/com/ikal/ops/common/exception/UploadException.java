package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageCatalog;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Signals a file upload (or related file workflow) failure (SKB §8.9, §15.4, §27).
 *
 * <p><strong>Add {@code UploadException}.</strong>
 *
 * <p>Thrown by the File module (and related services) when size, type, extension, content
 * signature, virus scan, filename sanitization, storage, or completion checks fail.
 *
 * <p>The stable API code is always {@link ErrorCodes#UPLOAD_FAILED}; finer client copy uses catalog
 * message keys such as {@code upload.file.too_large}. Localized mapping is handled by {@link
 * UploadErrorLocalizer} / {@link GlobalExceptionHandler}.
 *
 * <p>Never put storage keys, filesystem paths, scan engine internals, raw filenames with control
 * characters, secrets, SQL, or stack traces in the message exposed to clients.
 */
public class UploadException extends RuntimeException {

    private final String messageKey;
    private final UploadFailureReason reason;

    private UploadException(UploadFailureReason reason, String messageKey, String detail) {
        super(detail == null || detail.isBlank() ? defaultDetail(reason, messageKey) : detail);
        this.reason = reason;
        this.messageKey = normalizeMessageKey(messageKey);
    }

    /**
     * Generic upload failure (catalog key {@code error.upload.failed}).
     */
    public static UploadException generic() {
        return new UploadException(UploadFailureReason.FAILED, null, null);
    }

    /**
     * Known upload failure reason mapped to a catalog key.
     */
    public static UploadException of(UploadFailureReason reason) {
        Objects.requireNonNull(reason, "reason is required");
        return new UploadException(reason, null, null);
    }

    /**
     * Explicit catalog message key (e.g. {@code upload.file.too_large}).
     */
    public static UploadException forMessageKey(String messageKey) {
        Objects.requireNonNull(messageKey, "messageKey is required");
        return new UploadException(null, messageKey, null);
    }

    public static UploadException tooLarge() {
        return of(UploadFailureReason.FILE_TOO_LARGE);
    }

    public static UploadException typeNotAllowed() {
        return of(UploadFailureReason.TYPE_NOT_ALLOWED);
    }

    public static UploadException extensionNotAllowed() {
        return of(UploadFailureReason.EXTENSION_NOT_ALLOWED);
    }

    public static UploadException signatureMismatch() {
        return of(UploadFailureReason.SIGNATURE_MISMATCH);
    }

    public static UploadException scanFailed() {
        return of(UploadFailureReason.SCAN_FAILED);
    }

    public static UploadException scanPending() {
        return of(UploadFailureReason.SCAN_PENDING);
    }

    public static UploadException nameInvalid() {
        return of(UploadFailureReason.NAME_INVALID);
    }

    public static UploadException storageFailed() {
        return of(UploadFailureReason.STORAGE_FAILED);
    }

    public static UploadException downloadDenied() {
        return of(UploadFailureReason.DOWNLOAD_DENIED);
    }

    public static UploadException expired() {
        return of(UploadFailureReason.EXPIRED);
    }

    public Optional<UploadFailureReason> reason() {
        return Optional.ofNullable(reason);
    }

    public Optional<String> messageKey() {
        return Optional.ofNullable(messageKey);
    }

    /**
     * Resolved catalog key for localization (explicit key, reason key, or generic upload key).
     */
    public String resolvedMessageKey() {
        if (messageKey != null) {
            return messageKey;
        }
        if (reason != null) {
            return reason.messageKey();
        }
        return ErrorCodes.messageKey(ErrorCodes.UPLOAD_FAILED);
    }

    private static String defaultDetail(UploadFailureReason reason, String messageKey) {
        if (messageKey != null) {
            return messageKey;
        }
        if (reason != null) {
            return reason.messageKey();
        }
        return "upload.failed";
    }

    private static String normalizeMessageKey(String value) {
        if (value == null) {
            return null;
        }
        if (value.isBlank()) {
            throw new IllegalArgumentException("messageKey must not be blank");
        }
        String trimmed = value.trim();
        if (!trimmed.equals(trimmed.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("messageKey must be lowercase");
        }
        String normalized = trimmed;
        if (!normalized.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")) {
            throw new IllegalArgumentException("messageKey must be a stable dot-separated catalog key");
        }
        return normalized;
    }

    /**
     * Known upload failure modes with catalog keys (SKB §8.9 / §27 file rules).
     */
    public enum UploadFailureReason {
        FAILED(ErrorCodes.messageKey(ErrorCodes.UPLOAD_FAILED)),
        FILE_TOO_LARGE(MessageCatalog.UPLOAD_FILE_TOO_LARGE),
        TYPE_NOT_ALLOWED(MessageCatalog.UPLOAD_FILE_TYPE_NOT_ALLOWED),
        EXTENSION_NOT_ALLOWED("upload.file.extension_not_allowed"),
        SIGNATURE_MISMATCH("upload.file.signature_mismatch"),
        SCAN_FAILED(MessageCatalog.UPLOAD_FILE_SCAN_FAILED),
        SCAN_PENDING("upload.file.scan_pending"),
        NAME_INVALID("upload.file.name_invalid"),
        STORAGE_FAILED("upload.file.storage_failed"),
        DOWNLOAD_DENIED("upload.file.download_denied"),
        EXPIRED("upload.file.expired");

        private final String messageKey;

        UploadFailureReason(String messageKey) {
            this.messageKey = messageKey;
        }

        public String messageKey() {
            return messageKey;
        }
    }
}
