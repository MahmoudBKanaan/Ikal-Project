package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.UploadErrorLocalizer;
import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Guards SKB rule: Add localized upload error responses.
 *
 * <p>SKB §8.9 / §15.4 / §27 — upload errors use request locale via MessageService.
 */
@Tag("unit")
class LocalizedUploadErrorResponsesTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path LOCALIZER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "UploadErrorLocalizer.java");
    private static final Path EXCEPTION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "UploadException.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentLocalizedUploadErrorResponses() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Add localized upload error responses")
                .contains("UploadException")
                .contains("UploadErrorLocalizer")
                .contains("HttpStatus.BAD_REQUEST");

        assertThat(localizer)
                .contains("Add localized upload error responses")
                .contains("uploadFailedMessage")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(exception)
                .contains("tooLarge")
                .contains("forMessageKey")
                .contains("generic")
                .contains("UploadFailureReason");

        assertThat(standards)
                .contains("### Localized upload error responses (mandatory)")
                .contains("**Add localized upload error responses.**")
                .contains("upload.failed")
                .contains("upload.file.too_large");
    }

    @Test
    void should_localizeUploadErrorsByLocaleAndReason() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.upload.failed", Locale.ENGLISH, "File upload failed.");
        source.addMessage(
                MessageCatalog.UPLOAD_FILE_TOO_LARGE,
                Locale.ENGLISH,
                "The file exceeds the maximum allowed size.");
        source.addMessage(
                MessageCatalog.UPLOAD_FILE_TOO_LARGE,
                Locale.forLanguageTag("ar"),
                "يتجاوز الملف الحد الأقصى المسموح للحجم.");
        UploadErrorLocalizer localizer = new UploadErrorLocalizer(new MessageService(source));

        assertThat(localizer.toApiError(UploadException.tooLarge(), Locale.forLanguageTag("ar")).code())
                .isEqualTo(ErrorCodes.UPLOAD_FAILED);
        assertThat(localizer.messageForReason(
                        UploadException.UploadFailureReason.FILE_TOO_LARGE, Locale.forLanguageTag("ar")))
                .isEqualTo("يتجاوز الملف الحد الأقصى المسموح للحجم.");
    }
}
