package com.ikal.ops.file.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.common.exception.UploadException.UploadFailureReason;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

class FileSizeValidatorTest {
    private final FileSizeValidator validator =
            new FileSizeValidator(DataSize.ofMegabytes(10));

    @Test
    void acceptsMatchingSizesThroughConfiguredBoundary() {
        assertThat(validator.maximumBytes()).isEqualTo(10 * 1024 * 1024L);
        assertThatCode(() -> validator.validate(0, 0)).doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(10 * 1024 * 1024L, 10 * 1024 * 1024L))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsDeclaredOrReceivedSizeAboveLimitWithSafeUploadReason() {
        long overLimit = 10 * 1024 * 1024L + 1;

        assertTooLarge(overLimit, 1);
        assertTooLarge(1, overLimit);
    }

    @Test
    void rejectsNegativeAndMismatchedSizes() {
        assertThatThrownBy(() -> validator.validate(-1, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("file size must be non-negative");
        assertThatThrownBy(() -> validator.validate(100, 99))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("received file size does not match declared size");
    }

    private void assertTooLarge(long declaredBytes, long receivedBytes) {
        assertThatThrownBy(() -> validator.validate(declaredBytes, receivedBytes))
                .isInstanceOfSatisfying(UploadException.class, exception ->
                        assertThat(exception.reason()).contains(UploadFailureReason.FILE_TOO_LARGE));
    }
}
