package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.UploadException.UploadFailureReason;
import com.ikal.ops.common.i18n.MessageCatalog;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link UploadException} (SKB §15.4, §27).
 *
 * <p><strong>Add {@code UploadException}.</strong>
 */
@Tag("unit")
class UploadExceptionTest {

    @Test
    void genericUsesStandardUploadFailedMessageKey() {
        UploadException exception = UploadException.generic();

        assertThat(exception.resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.UPLOAD_FAILED));
        assertThat(exception.reason()).contains(UploadFailureReason.FAILED);
        assertThat(exception.messageKey()).isEmpty();
        assertThat(exception).isInstanceOf(RuntimeException.class);
        assertThat(exception.getMessage()).isEqualTo(ErrorCodes.messageKey(ErrorCodes.UPLOAD_FAILED));
    }

    @Test
    void ofUsesReasonCatalogKey() {
        UploadException exception = UploadException.of(UploadFailureReason.FILE_TOO_LARGE);

        assertThat(exception.resolvedMessageKey()).isEqualTo(MessageCatalog.UPLOAD_FILE_TOO_LARGE);
        assertThat(exception.reason()).contains(UploadFailureReason.FILE_TOO_LARGE);
    }

    @Test
    void forMessageKeyUsesExplicitKey() {
        UploadException exception = UploadException.forMessageKey("upload.file.scan_failed");

        assertThat(exception.resolvedMessageKey()).isEqualTo("upload.file.scan_failed");
        assertThat(exception.messageKey()).contains("upload.file.scan_failed");
        assertThat(exception.reason()).isEmpty();
    }

    @Test
    void convenienceFactoriesResolveExpectedKeys() {
        assertThat(UploadException.tooLarge().resolvedMessageKey())
                .isEqualTo(MessageCatalog.UPLOAD_FILE_TOO_LARGE);
        assertThat(UploadException.typeNotAllowed().resolvedMessageKey())
                .isEqualTo(MessageCatalog.UPLOAD_FILE_TYPE_NOT_ALLOWED);
        assertThat(UploadException.extensionNotAllowed().resolvedMessageKey())
                .isEqualTo("upload.file.extension_not_allowed");
        assertThat(UploadException.signatureMismatch().resolvedMessageKey())
                .isEqualTo("upload.file.signature_mismatch");
        assertThat(UploadException.scanFailed().resolvedMessageKey())
                .isEqualTo(MessageCatalog.UPLOAD_FILE_SCAN_FAILED);
        assertThat(UploadException.scanPending().resolvedMessageKey())
                .isEqualTo("upload.file.scan_pending");
        assertThat(UploadException.nameInvalid().resolvedMessageKey())
                .isEqualTo("upload.file.name_invalid");
        assertThat(UploadException.storageFailed().resolvedMessageKey())
                .isEqualTo("upload.file.storage_failed");
        assertThat(UploadException.downloadDenied().resolvedMessageKey())
                .isEqualTo("upload.file.download_denied");
        assertThat(UploadException.expired().resolvedMessageKey())
                .isEqualTo("upload.file.expired");
    }

    @Test
    void forMessageKeyRejectsNullBlankAndUnsafeKeys() {
        assertThatThrownBy(() -> UploadException.forMessageKey(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> UploadException.forMessageKey(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UploadException.forMessageKey("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UploadException.forMessageKey("Upload.Failed"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ofRejectsNullReason() {
        assertThatThrownBy(() -> UploadException.of(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void messageDoesNotExposePathsOrSecrets() {
        assertThat(UploadException.storageFailed().getMessage())
                .isEqualTo("upload.file.storage_failed")
                .doesNotContain("s3://")
                .doesNotContain("password")
                .doesNotContain("token")
                .doesNotContain("C:\\");
    }

    @Test
    void allFailureReasonsHaveStableCatalogKeys() {
        for (UploadFailureReason reason : UploadFailureReason.values()) {
            assertThat(reason.messageKey())
                    .isNotBlank()
                    .matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+");
            assertThat(UploadException.of(reason).resolvedMessageKey()).isEqualTo(reason.messageKey());
        }
    }
}
