package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.UnicodeCodePointLength;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add reusable Unicode code-point length validator.
 *
 * <p>SKB §8.7 — Count length by Unicode code points, not bytes.
 */
@Tag("unit")
class UnicodeCodePointLengthValidatorTest {

    private static final Path UTILS = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "UnicodeCodePointLength.java");
    private static final Path ANNOTATION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "CodePointLength.java");
    private static final Path VALIDATOR = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "CodePointLengthValidator.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path CREATE_BRAND = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "brand", "dto", "CreateBrandRequest.java");

    @Test
    void should_documentUnicodeCodePointLengthValidator() throws IOException {
        String utils = Files.readString(UTILS, StandardCharsets.UTF_8);
        String annotation = Files.readString(ANNOTATION, StandardCharsets.UTF_8);
        String validator = Files.readString(VALIDATOR, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String createBrand = Files.readString(CREATE_BRAND, StandardCharsets.UTF_8);

        assertThat(utils)
                .contains("Add reusable Unicode code-point length validator")
                .contains("codePointCount");

        assertThat(annotation)
                .contains("Add reusable Unicode code-point length validator")
                .contains("@Constraint")
                .contains("CodePointLengthValidator");

        assertThat(validator).contains("UnicodeCodePointLength.isBetween");

        assertThat(standards)
                .contains("### Unicode code-point length validator (mandatory)")
                .contains("**Add reusable Unicode code-point length validator.**")
                .contains("@CodePointLength");

        assertThat(createBrand).contains("@CodePointLength");
    }

    @Test
    void should_exposeReusableCodePointLengthApi() {
        assertThat(CodePointLength.class.isAnnotation()).isTrue();
        assertThat(UnicodeCodePointLength.of("شباب")).isEqualTo(4);
        assertThat(UnicodeCodePointLength.isAtMost("شباب", 4)).isTrue();
    }
}
