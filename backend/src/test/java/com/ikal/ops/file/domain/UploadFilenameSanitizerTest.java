package com.ikal.ops.file.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class UploadFilenameSanitizerTest {

    @Test
    void preservesArabicDisplayFilenameIncludingSpacesAndDiacritics() {
        String filename = "  قائمة طعام شَهْلا الرمضانية.pdf  ";

        assertThat(UploadFilenameSanitizer.sanitizeDisplay(filename))
                .isEqualTo("قائمة طعام شَهْلا الرمضانية.pdf");
    }

    @Test
    void preservesMixedArabicLatinDigitsAndCommonDisplayPunctuation() {
        String filename = "CheesyPal-قائمة_الصيف-2026 (نهائي).PNG";

        assertThat(UploadFilenameSanitizer.sanitizeDisplay(filename))
                .isEqualTo(filename);
    }

    @Test
    void removesPathSeparatorsAndControlCharactersWithoutRemovingArabicText() {
        String unsafe = "../السير\u0000ة\\الذاتية\n.pdf";

        String sanitized = UploadFilenameSanitizer.sanitizeDisplay(unsafe);

        assertThat(sanitized).isEqualTo("..السيرةالذاتية.pdf");
        assertThat(sanitized).doesNotContain("/", "\\", "\u0000", "\n");
    }

    @Test
    void appliesTheSameArabicPreservationToOriginalFilenameMetadata() {
        String filename = "  مجلد/سيرة ذاتية\\محمد.pdf  ";

        assertThat(UploadFilenameSanitizer.sanitizeOriginal(filename))
                .isEqualTo("مجلدسيرة ذاتيةمحمد.pdf");
    }

    @Test
    void acceptsArabicFilenameAtMaximumDatabaseLength() {
        String filename = "ع".repeat(251) + ".pdf";

        assertThat(UploadFilenameSanitizer.sanitizeDisplay(filename))
                .hasSize(255)
                .isEqualTo(filename);
    }

    @Test
    void rejectsArabicFilenameBeyondMaximumDatabaseLength() {
        String filename = "ع".repeat(252) + ".pdf";

        assertThatThrownBy(() -> UploadFilenameSanitizer.sanitizeDisplay(filename))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("value exceeds maximum length 255");
    }
}
