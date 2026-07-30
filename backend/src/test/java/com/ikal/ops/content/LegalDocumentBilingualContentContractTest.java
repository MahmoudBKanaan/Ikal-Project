package com.ikal.ops.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.dto.ContentManagementDtos;
import com.ikal.ops.content.dto.PublicLegalDocumentResponse;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class LegalDocumentBilingualContentContractTest {

    @Test
    void legalDocumentMapsTitlesAndBodiesToExplicitRequiredLanguageColumns() throws Exception {
        assertColumn("titleEn", "title_en", "", 255);
        assertColumn("titleAr", "title_ar", "", 255);
        assertColumn("bodyEn", "body_en", "TEXT", 255);
        assertColumn("bodyAr", "body_ar", "TEXT", 255);
    }

    @Test
    void schemaCreatesAndConstrainsAllFourLanguageColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V97__create_content_legal_documents.sql"));

        assertThat(migration).contains("title_en VARCHAR(255) NOT NULL",
                "title_ar VARCHAR(255) NOT NULL", "body_en TEXT NOT NULL",
                "body_ar TEXT NOT NULL", "ck_legal_documents_title_en_not_blank",
                "ck_legal_documents_title_ar_not_blank",
                "ck_legal_documents_body_en_not_blank",
                "ck_legal_documents_body_ar_not_blank");
    }

    @Test
    void creationUpdateAndNextVersionRequireAllBilingualContent() {
        LegalDocument document = document("1.0", "Privacy", "الخصوصية",
                "<p>English policy</p>", "<p>السياسة العربية</p>");

        assertThat(document.getTitleEn()).isEqualTo("Privacy");
        assertThat(document.getTitleAr()).isEqualTo("الخصوصية");
        assertThat(document.getBodyEn()).isEqualTo("<p>English policy</p>");
        assertThat(document.getBodyAr()).isEqualTo("<p>السياسة العربية</p>");

        LegalDocument next = document.createNextVersion("2.0", "Privacy v2", "الخصوصية ٢",
                "<p>Updated</p>", "<p>محدّث</p>");
        assertThat(next.getTitleEn()).isEqualTo("Privacy v2");
        assertThat(next.getTitleAr()).isEqualTo("الخصوصية ٢");
        assertThat(next.getBodyEn()).isEqualTo("<p>Updated</p>");
        assertThat(next.getBodyAr()).isEqualTo("<p>محدّث</p>");

        assertThatThrownBy(() -> document("1.0", "Privacy", " ", "English", "العربية"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleAr is required");
        assertThatThrownBy(() -> document("1.0", "Privacy", "الخصوصية", "English", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("bodyAr is required");
    }

    @Test
    void bothBodiesUseTheSamePersistenceSanitizationBoundary() throws Exception {
        String domain = source("content/domain/LegalDocument.java");

        assertThat(domain).contains("bodyEn = sanitizeBody(bodyEn",
                "bodyAr = sanitizeBody(bodyAr", "RichTextSanitizer.sanitizeCmsHtml",
                "@PrePersist", "@PreUpdate");
    }

    @Test
    void managementAndPublicContractsPreserveBilingualAndLocalizedBoundaries() throws Exception {
        assertPair(ContentManagementDtos.LegalDocumentRequest.class, "title", "body");
        assertPair(ContentManagementDtos.LegalDocumentResponse.class, "title", "body");
        assertThat(componentNames(PublicLegalDocumentResponse.class))
                .contains("title", "body")
                .doesNotContain("titleEn", "titleAr", "bodyEn", "bodyAr");

        String service = source("content/service/DefaultContentManagementService.java");
        assertThat(service).contains("addIfChanged(changedFields, \"titleEn\"",
                "addIfChanged(changedFields, \"titleAr\"",
                "addIfChanged(changedFields, \"bodyEn\"",
                "addIfChanged(changedFields, \"bodyAr\"",
                "recordLegalDocumentChanged");
    }

    @Test
    void publicLocaleResolutionSupportsBothTitlesAndBodies() {
        assertThat(LocalizedDisplayFieldResolver.displayTitle("الخصوصية", "Privacy", "en"))
                .isEqualTo("Privacy");
        assertThat(LocalizedDisplayFieldResolver.displayTitle("الخصوصية", "Privacy", "ar"))
                .isEqualTo("الخصوصية");
        assertThat(LocalizedDisplayFieldResolver.resolve("النص العربي", "English body", "en"))
                .isEqualTo("English body");
        assertThat(LocalizedDisplayFieldResolver.resolve("النص العربي", "English body", "ar"))
                .isEqualTo("النص العربي");
    }

    private static LegalDocument document(
            String version, String titleEn, String titleAr, String bodyEn, String bodyAr) {
        return new LegalDocument(LegalDocumentType.PRIVACY_POLICY,
                version, titleEn, titleAr, bodyEn, bodyAr);
    }

    private static void assertColumn(
            String fieldName, String columnName, String definition, int length) throws Exception {
        Field field = LegalDocument.class.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        if (definition.isEmpty()) assertThat(column.length()).isEqualTo(length);
        else assertThat(column.columnDefinition()).isEqualTo(definition);
    }

    private static void assertPair(Class<?> type, String... bases) {
        assertThat(componentNames(type)).as(type.getSimpleName())
                .contains(Arrays.stream(bases)
                        .flatMap(base -> java.util.stream.Stream.of(base + "En", base + "Ar"))
                        .toArray(String[]::new));
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
