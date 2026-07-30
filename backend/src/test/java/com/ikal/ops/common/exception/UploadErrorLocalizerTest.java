package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.UploadException.UploadFailureReason;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Unit tests for localized upload error text (SKB §15.4).
 *
 * <p><strong>Add localized upload error responses.</strong>
 */
@Tag("unit")
class UploadErrorLocalizerTest {

    private UploadErrorLocalizer localizer;

    @BeforeEach
    void setUp() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.upload.failed", Locale.ENGLISH, "File upload failed.");
        source.addMessage("error.upload.failed", Locale.forLanguageTag("ar"), "فشل رفع الملف.");
        source.addMessage(MessageCatalog.UPLOAD_FILE_TOO_LARGE, Locale.ENGLISH, "The file exceeds the maximum allowed size.");
        source.addMessage(
                MessageCatalog.UPLOAD_FILE_TOO_LARGE,
                Locale.forLanguageTag("ar"),
                "يتجاوز الملف الحد الأقصى المسموح للحجم.");
        source.addMessage(
                MessageCatalog.UPLOAD_FILE_SCAN_FAILED, Locale.ENGLISH, "The file failed the security scan.");
        source.addMessage(
                MessageCatalog.UPLOAD_FILE_SCAN_FAILED,
                Locale.forLanguageTag("ar"),
                "فشل الملف في فحص الأمان.");
        localizer = new UploadErrorLocalizer(new MessageService(source));
    }

    @Test
    void genericUploadMessageIsLocalized() {
        assertThat(localizer.uploadFailedMessage(Locale.ENGLISH)).isEqualTo("File upload failed.");
        assertThat(localizer.uploadFailedMessage(Locale.forLanguageTag("ar"))).isEqualTo("فشل رفع الملف.");
        assertThat(localizer.uploadFailedMessageAr()).isEqualTo("فشل رفع الملف.");
    }

    @Test
    void reasonSpecificMessageIsLocalized() {
        assertThat(localizer.messageForReason(UploadFailureReason.FILE_TOO_LARGE, Locale.ENGLISH))
                .isEqualTo("The file exceeds the maximum allowed size.");
        assertThat(localizer.messageForReason(UploadFailureReason.FILE_TOO_LARGE, Locale.forLanguageTag("ar")))
                .isEqualTo("يتجاوز الملف الحد الأقصى المسموح للحجم.");
    }

    @Test
    void unknownKeyFallsBackToGenericMessage() {
        assertThat(localizer.messageForKey("upload.file.unknown_reason", Locale.ENGLISH))
                .isEqualTo("File upload failed.");
    }

    @Test
    void toApiErrorFromGenericException() {
        ApiError error = localizer.toApiError(UploadException.generic(), Locale.ENGLISH);

        assertThat(error.code()).isEqualTo(ErrorCodes.UPLOAD_FAILED);
        assertThat(error.message()).isEqualTo("File upload failed.");
        assertThat(error.messageAr()).isEqualTo("فشل رفع الملف.");
    }

    @Test
    void toApiErrorFromTooLargeUsesReasonCopy() {
        ApiError error = localizer.toApiError(UploadException.tooLarge(), Locale.forLanguageTag("ar"));

        assertThat(error.code()).isEqualTo(ErrorCodes.UPLOAD_FAILED);
        assertThat(error.message()).isEqualTo("يتجاوز الملف الحد الأقصى المسموح للحجم.");
        assertThat(error.messageAr()).isEqualTo("يتجاوز الملف الحد الأقصى المسموح للحجم.");
    }

    @Test
    void toApiErrorFromExplicitMessageKey() {
        ApiError error = localizer.toApiError(
                UploadException.forMessageKey(MessageCatalog.UPLOAD_FILE_SCAN_FAILED), Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("The file failed the security scan.");
        assertThat(error.messageAr()).isEqualTo("فشل الملف في فحص الأمان.");
    }

    @Test
    void toApiErrorEnglishStillPopulatesMessageAr() {
        ApiError error = localizer.toApiError(Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("File upload failed.");
        assertThat(error.messageAr()).isEqualTo("فشل رفع الملف.");
    }

    @Test
    void toApiErrorFromReasonUsesStableCode() {
        ApiError error = localizer.toApiError(UploadFailureReason.SCAN_FAILED, Locale.ENGLISH);

        assertThat(error.code()).isEqualTo(ErrorCodes.UPLOAD_FAILED);
        assertThat(error.message()).isEqualTo("The file failed the security scan.");
    }

    @Test
    void exceptionRejectsUnsafeMessageKeys() {
        assertThatThrownBy(() -> UploadException.forMessageKey("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void fallsBackToEnglishWhenArabicMissing() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.upload.failed", Locale.ENGLISH, "File upload failed.");
        UploadErrorLocalizer englishOnly = new UploadErrorLocalizer(new MessageService(source));

        assertThat(englishOnly.uploadFailedMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("File upload failed.");
    }

    @Test
    void convenienceFactoriesResolveExpectedKeys() {
        assertThat(UploadException.tooLarge().resolvedMessageKey())
                .isEqualTo(MessageCatalog.UPLOAD_FILE_TOO_LARGE);
        assertThat(UploadException.typeNotAllowed().resolvedMessageKey())
                .isEqualTo(MessageCatalog.UPLOAD_FILE_TYPE_NOT_ALLOWED);
        assertThat(UploadException.scanFailed().resolvedMessageKey())
                .isEqualTo(MessageCatalog.UPLOAD_FILE_SCAN_FAILED);
        assertThat(UploadException.storageFailed().resolvedMessageKey())
                .isEqualTo("upload.file.storage_failed");
    }
}
