package com.ikal.ops.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.content.domain.ContentBlock;
import com.ikal.ops.content.domain.ContentBlockType;
import com.ikal.ops.content.dto.ContentManagementDtos;
import com.ikal.ops.content.dto.PublicContentBlockResponse;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class PublicPageBilingualContentContractTest {

    @Test
    void contentBlockMapsContentToExplicitRequiredLanguageColumns() throws Exception {
        assertTextColumn("contentEn", "content_en");
        assertTextColumn("contentAr", "content_ar");
    }

    @Test
    void contentBlockSchemaCreatesAndConstrainsBothContentColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V94__create_content_blocks.sql"));

        assertThat(migration).contains("content_en TEXT NOT NULL", "content_ar TEXT NOT NULL",
                "ck_content_blocks_content_en_not_blank",
                "CHECK (btrim(content_en) <> '')",
                "ck_content_blocks_content_ar_not_blank",
                "CHECK (btrim(content_ar) <> '')");
    }

    @Test
    void creationAndUpdateRequireAndPreserveBothLanguages() {
        ContentBlock block = new ContentBlock(UUID.randomUUID(), "introduction",
                "<p>Welcome</p>", "<p>مرحباً</p>", ContentBlockType.RICH_TEXT, 0);

        assertThat(block.getContentEn()).isEqualTo("<p>Welcome</p>");
        assertThat(block.getContentAr()).isEqualTo("<p>مرحباً</p>");
        block.updateContent("<p>Updated</p>", "<p>محدّث</p>", ContentBlockType.RICH_TEXT);
        assertThat(block.getContentEn()).isEqualTo("<p>Updated</p>");
        assertThat(block.getContentAr()).isEqualTo("<p>محدّث</p>");

        assertThatThrownBy(() -> new ContentBlock(UUID.randomUUID(), "hero",
                "English", " ", ContentBlockType.HERO, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentAr is required");
        assertThatThrownBy(() -> block.updateContent(
                " ", "العربية", ContentBlockType.RICH_TEXT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentEn is required");
    }

    @Test
    void bothLanguagesPassThroughTheSameRichTextSanitizer() throws Exception {
        String domain = source("content/domain/ContentBlock.java");

        assertThat(domain).contains(
                "this.contentEn = sanitizeRequired(contentEn",
                "this.contentAr = sanitizeRequired(contentAr",
                "contentEn = sanitizeRequired(contentEn",
                "contentAr = sanitizeRequired(contentAr",
                "RichTextSanitizer.sanitizeCmsHtml");
    }

    @Test
    void publicLocaleResolutionSupportsArabicAndEnglishContent() {
        String contentEn = "<p>Welcome</p>";
        String contentAr = "<p>مرحباً</p>";

        assertThat(LocalizedDisplayFieldResolver.resolve(contentAr, contentEn, "en-SA"))
                .isEqualTo(contentEn);
        assertThat(LocalizedDisplayFieldResolver.resolve(contentAr, contentEn, "ar-SA"))
                .isEqualTo(contentAr);
    }

    @Test
    void managementKeepsBothContentsWhilePublicResponseIsSafelyLocalized() throws Exception {
        assertPair(ContentManagementDtos.ContentBlockRequest.class);
        assertPair(ContentManagementDtos.ContentBlockUpdateRequest.class);
        assertPair(ContentManagementDtos.ContentBlockResponse.class);
        assertThat(componentNames(PublicContentBlockResponse.class))
                .contains("content")
                .doesNotContain("contentEn", "contentAr");

        String query = source("content/service/PublicPageQueryService.java");
        assertThat(query).contains("block.getContentAr()", "block.getContentEn()",
                "LocalizedDisplayFieldResolver.resolve", "ContentBlockStatus.ACTIVE");
    }

    private static void assertTextColumn(String fieldName, String columnName) throws Exception {
        Field field = ContentBlock.class.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.columnDefinition()).isEqualTo("TEXT");
    }

    private static void assertPair(Class<?> type) {
        assertThat(componentNames(type)).as(type.getSimpleName()).contains("contentEn", "contentAr");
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
