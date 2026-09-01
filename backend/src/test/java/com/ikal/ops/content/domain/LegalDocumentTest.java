package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class LegalDocumentTest {

    @Test
    void createsDraftVersionedBilingualLegalDocument() {
        LegalDocument document = document("1.0.0");

        assertThat(document.getType()).isEqualTo(LegalDocumentType.PRIVACY_POLICY);
        assertThat(document.getDocumentVersion()).isEqualTo("1.0.0");
        assertThat(document.getTitleEn()).isEqualTo("Privacy Policy");
        assertThat(document.getTitleAr()).isEqualTo("سياسة الخصوصية");
        assertThat(document.getBodyEn()).contains("privacy", "<p>");
        assertThat(document.getBodyAr()).contains("بياناتك", "<p>");
        assertThat(document.getStatus()).isEqualTo(LegalDocumentStatus.DRAFT);
        assertThat(document.getPublishedAt()).isNull();
    }

    @Test
    void sanitizesBothLegalDocumentBodiesAndPreservesArabic() {
        LegalDocument document = new LegalDocument(
                LegalDocumentType.TERMS_AND_CONDITIONS,
                "2026.1",
                "Terms and Conditions",
                "الشروط والأحكام",
                "<p onclick=\"bad()\">Terms</p><script>alert(1)</script>",
                "<p>تسري هذه الشروط</p><iframe src=\"evil\"></iframe>");

        assertThat(document.getBodyEn())
                .contains("Terms").doesNotContainIgnoringCase("onclick", "script", "alert");
        assertThat(document.getBodyAr())
                .contains("تسري هذه الشروط").doesNotContainIgnoringCase("iframe", "evil");
    }

    @Test
    void validatesTypeVersionTitlesAndBodies() {
        assertThatThrownBy(() -> new LegalDocument(
                        null, "1.0", "Title", "العنوان", "Body", "النص"))
                .isInstanceOf(NullPointerException.class).hasMessage("type is required");
        assertThatThrownBy(() -> document(" "))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("version is required");
        assertThatThrownBy(() -> document("version with spaces"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("version must be a version identifier, not content");
        assertThatThrownBy(() -> new LegalDocument(
                        LegalDocumentType.PRIVACY_POLICY, "1.0", " ", "العنوان", "Body", "النص"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleEn is required");
        assertThatThrownBy(() -> new LegalDocument(
                        LegalDocumentType.PRIVACY_POLICY, "1.0", "Title", "العنوان",
                        "Body", "<script>x</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("bodyAr is required");
    }

    @Test
    void acceptsSkbVersionIdentifiersUpToDatabaseLimitAndRejectsLongerValues() {
        String maximumVersion = "v" + "1".repeat(63);

        assertThat(document("2026.07-v3").getDocumentVersion()).isEqualTo("2026.07-v3");
        assertThat(document(maximumVersion).getDocumentVersion()).hasSize(64);
        assertThatThrownBy(() -> document("v" + "1".repeat(64)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("version must be a version identifier, not content");
    }

    @Test
    void enforcesDatabaseLengthForEnglishAndArabicLegalDocumentTitles() {
        LegalDocument document = new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, "1.0",
                "E".repeat(255), "ع".repeat(255), "Body", "النص");

        assertThat(document.getTitleEn()).hasSize(255);
        assertThat(document.getTitleAr()).hasSize(255);
        assertThatThrownBy(() -> new LegalDocument(
                        LegalDocumentType.PRIVACY_POLICY, "1.1",
                        "E".repeat(256), "العنوان", "Body", "النص"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleEn is invalid");
        assertThatThrownBy(() -> new LegalDocument(
                        LegalDocumentType.PRIVACY_POLICY, "1.2",
                        "Title", "ع".repeat(256), "Body", "النص"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleAr is invalid");
    }

    @Test
    void rejectedBilingualUpdateDoesNotPartiallyReplaceLegalDocumentFields() {
        LegalDocument document = document("1.0");

        assertThatThrownBy(() -> document.update(
                        "1.0", "Changed title", "عنوان محدث",
                        "<p>Changed body</p>", "<script>unsafe()</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("bodyAr is required");

        assertThat(document.getDocumentVersion()).isEqualTo("1.0");
        assertThat(document.getTitleEn()).isEqualTo("Privacy Policy");
        assertThat(document.getTitleAr()).isEqualTo("سياسة الخصوصية");
        assertThat(document.getBodyEn()).contains("protect your privacy");
        assertThat(document.getBodyAr()).contains("نحمي بياناتك وخصوصيتك");
    }

    @Test
    void updatesAndControlsPublicationLifecycleWithoutPartialNullPublish() {
        LegalDocument document = document("1.0");
        Instant publishedAt = Instant.parse("2026-07-14T12:00:00Z");

        document.update(
                "1.0", "Updated Privacy Policy", "سياسة الخصوصية المحدثة",
                "<p>Updated body</p>", "<p>النص المحدث</p>");
        assertThatThrownBy(() -> document.publish(null))
                .isInstanceOf(NullPointerException.class).hasMessage("publishedAt is required");
        assertThat(document.getStatus()).isEqualTo(LegalDocumentStatus.DRAFT);

        document.publish(publishedAt);
        assertThat(document.getDocumentVersion()).isEqualTo("1.0");
        assertThat(document.getStatus()).isEqualTo(LegalDocumentStatus.PUBLISHED);
        assertThat(document.getPublishedAt()).isEqualTo(publishedAt);
        document.archive();
        assertThat(document.getStatus()).isEqualTo(LegalDocumentStatus.ARCHIVED);
        assertThatThrownBy(() -> document.publish(publishedAt.plusSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Legal document cannot transition from ARCHIVED to PUBLISHED");
        document.moveToDraft();
        assertThat(document.getPublishedAt()).isNull();
    }

    @Test
    void keepsVersionIdentifierImmutableAndCreatesSeparateNextVersionDraft() {
        LegalDocument current = document("1.0");

        assertThatThrownBy(() -> current.update(
                        "2.0", "Changed", "محدث", "Changed body", "النص المحدث"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("version is immutable; create a new document version");

        LegalDocument next = current.createNextVersion(
                "2.0", "Privacy Policy v2", "سياسة الخصوصية ٢",
                "<p>Version two</p>", "<p>الإصدار الثاني</p>");

        assertThat(current.getDocumentVersion()).isEqualTo("1.0");
        assertThat(current.getTitleEn()).isEqualTo("Privacy Policy");
        assertThat(next).isNotSameAs(current);
        assertThat(next.getType()).isEqualTo(current.getType());
        assertThat(next.getDocumentVersion()).isEqualTo("2.0");
        assertThat(next.getStatus()).isEqualTo(LegalDocumentStatus.DRAFT);
        assertThat(next.getPublishedAt()).isNull();
        assertThatThrownBy(() -> current.createNextVersion(
                        "1.0", "Same", "نفسه", "Body", "النص"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("next version must differ from current version");
    }

    @Test
    void definesExactSkbLegalDocumentTypes() {
        assertThat(LegalDocumentType.values()).extracting(Enum::name).containsExactly(
                "PRIVACY_POLICY", "TERMS_AND_CONDITIONS", "COOKIE_POLICY",
                "LOYALTY_PROGRAM", "APPLICANT_PRIVACY_NOTICE", "CUSTOMER_PRIVACY_NOTICE",
                "EMPLOYEE_PRIVACY_NOTICE", "REFUND_POLICY", "DELIVERY_POLICY");
    }

    @Test
    void usesSkbJpaMappingAndSeparateBusinessVersionColumn() throws Exception {
        assertThat(LegalDocument.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(LegalDocument.class.getAnnotation(Table.class).name()).isEqualTo("legal_documents");
        Constructor<LegalDocument> constructor = LegalDocument.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("type", "type", false);
        assertField("documentVersion", "document_version", false);
        assertThat(field("documentVersion").getAnnotation(Column.class).updatable()).isFalse();
        assertField("titleEn", "title_en", false);
        assertField("titleAr", "title_ar", false);
        assertField("bodyEn", "body_en", false);
        assertField("bodyAr", "body_ar", false);
        assertThat(field("titleEn").getAnnotation(Column.class).length()).isEqualTo(255);
        assertThat(field("titleAr").getAnnotation(Column.class).length()).isEqualTo(255);
        assertThat(field("bodyEn").getAnnotation(Column.class).columnDefinition())
                .isEqualTo("TEXT");
        assertThat(field("bodyAr").getAnnotation(Column.class).columnDefinition())
                .isEqualTo("TEXT");
        assertField("status", "status", false);
        assertField("publishedAt", "published_at", true);
        assertThat(field("type").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static LegalDocument document(String version) {
        return new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, version,
                "Privacy Policy", "سياسة الخصوصية",
                "<p>We protect your privacy.</p>", "<p>نحمي بياناتك وخصوصيتك.</p>");
    }

    private static Field field(String name) throws NoSuchFieldException {
        return LegalDocument.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
