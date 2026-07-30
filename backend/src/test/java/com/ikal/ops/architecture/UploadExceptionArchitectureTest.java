package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.common.i18n.MessageCatalog;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add {@code UploadException}.
 *
 * <p>SKB §8.9 / §15.4 / §27 — file upload failures use a dedicated exception type.
 */
@Tag("unit")
class UploadExceptionArchitectureTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path EXCEPTION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "UploadException.java");
    private static final Path LOCALIZER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "UploadErrorLocalizer.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentUploadException() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("UploadException")
                .contains("UploadErrorLocalizer")
                .contains("HttpStatus.BAD_REQUEST");

        assertThat(exception)
                .contains("Add {@code UploadException}")
                .contains("UploadFailureReason")
                .contains("tooLarge")
                .contains("forMessageKey")
                .contains("generic")
                .contains("resolvedMessageKey");

        assertThat(localizer)
                .contains("UploadException")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(standards)
                .contains("### UploadException (mandatory)")
                .contains("**Add `UploadException`.**")
                .contains("upload.failed");
    }

    @Test
    void should_resolveStableApiCodeAndMessageKeys() {
        assertThat(ErrorCodes.UPLOAD_FAILED).isEqualTo("upload.failed");
        assertThat(UploadException.generic().resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.UPLOAD_FAILED));
        assertThat(UploadException.tooLarge().resolvedMessageKey())
                .isEqualTo(MessageCatalog.UPLOAD_FILE_TOO_LARGE);
    }
}
