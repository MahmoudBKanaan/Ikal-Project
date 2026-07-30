package com.ikal.ops.file.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.common.exception.UploadException.UploadFailureReason;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class FileSignatureValidatorTest {
    private final FileSignatureValidator validator = new FileSignatureValidator();

    @Test
    void acceptsKnownImagePdfOfficeAndArabicTextSignatures() {
        assertThatCode(() -> validator.validate(
                bytes(0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a), "image/png"))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate("%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII),
                "application/pdf")).doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(bytes(0x50, 0x4b, 0x03, 0x04),
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate("الاسم,الهاتف\nأحمد,0500000000"
                .getBytes(StandardCharsets.UTF_8), "text/csv")).doesNotThrowAnyException();
    }

    @Test
    void rejectsSpoofedTruncatedEmptyAndUnsupportedContent() {
        assertSignatureMismatch("<script>".getBytes(StandardCharsets.UTF_8), "image/png");
        assertSignatureMismatch(bytes(0x89, 0x50), "image/png");
        assertSignatureMismatch(new byte[0], "application/pdf");
        assertSignatureMismatch(bytes(0x4d, 0x5a), "application/octet-stream");
        assertSignatureMismatch(bytes(0xff, 0xfe, 0x00), "text/plain");
    }

    @Test
    void rejectsKnownMagicBytesWhenTheyDoNotMatchDeclaredMimeType() {
        byte[] png = bytes(0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a);
        byte[] jpeg = bytes(0xff, 0xd8, 0xff, 0xe0);
        byte[] pdf = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
        byte[] gif = "GIF89a".getBytes(StandardCharsets.US_ASCII);
        byte[] webp = bytes(
                0x52, 0x49, 0x46, 0x46, 0x04, 0x00, 0x00, 0x00,
                0x57, 0x45, 0x42, 0x50);

        assertSignatureMismatch(png, "image/jpeg");
        assertSignatureMismatch(jpeg, "image/png");
        assertSignatureMismatch(pdf, "image/png");
        assertSignatureMismatch(gif, "image/jpeg");
        assertSignatureMismatch(webp, "image/png");
        assertSignatureMismatch("safe Arabic text: قائمة".getBytes(StandardCharsets.UTF_8),
                "application/pdf");
    }

    @Test
    void rejectsOfficeContainerMagicBytesWhenDeclaredAsAnotherFileFamily() {
        byte[] legacyOffice = bytes(
                0xd0, 0xcf, 0x11, 0xe0, 0xa1, 0xb1, 0x1a, 0xe1);
        byte[] zipOffice = bytes(0x50, 0x4b, 0x03, 0x04);

        assertSignatureMismatch(legacyOffice, "application/pdf");
        assertSignatureMismatch(legacyOffice,
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        assertSignatureMismatch(zipOffice, "application/msword");
        assertSignatureMismatch(zipOffice, "application/pdf");
    }

    @Test
    void blocksRenamedExecutableMagicBytesAndShebangScripts() {
        assertSignatureMismatch(bytes(0x4d, 0x5a, 0x90, 0x00), "text/plain");
        assertSignatureMismatch(bytes(0x7f, 0x45, 0x4c, 0x46), "application/pdf");
        assertSignatureMismatch(bytes(0xca, 0xfe, 0xba, 0xbe), "image/png");
        assertSignatureMismatch(bytes(0xfe, 0xed, 0xfa, 0xcf), "application/pdf");
        assertSignatureMismatch("#!/bin/sh\necho unsafe".getBytes(StandardCharsets.UTF_8),
                "text/plain");
        assertSignatureMismatch(bytes(0xef, 0xbb, 0xbf, 0x23, 0x21, 0x2f),
                "text/plain");
    }

    private void assertSignatureMismatch(byte[] content, String contentType) {
        assertThatThrownBy(() -> validator.validate(content, contentType))
                .isInstanceOfSatisfying(UploadException.class, exception ->
                        assertThat(exception.reason()).contains(UploadFailureReason.SIGNATURE_MISMATCH));
    }

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int index = 0; index < values.length; index++) {
            result[index] = (byte) values[index];
        }
        return result;
    }
}
