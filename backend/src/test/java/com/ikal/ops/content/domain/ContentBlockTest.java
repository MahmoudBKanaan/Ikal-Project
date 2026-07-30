package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContentBlockTest {

    @Test
    void createsActiveOrderedBilingualBlockOwnedByPage() {
        UUID pageId = UUID.randomUUID();
        ContentBlock block = new ContentBlock(
                pageId,
                "hero-introduction",
                "<p>Welcome to <strong>Ikal</strong></p>",
                "<p>مرحباً بكم في <strong>إكال</strong></p>",
                ContentBlockType.HERO,
                0);

        assertThat(block.getPageId()).isEqualTo(pageId);
        assertThat(block.getBlockKey()).isEqualTo("hero-introduction");
        assertThat(block.getContentEn()).contains("Welcome", "<strong>");
        assertThat(block.getContentAr()).contains("مرحباً", "إكال", "<strong>");
        assertThat(block.getType()).isEqualTo(ContentBlockType.HERO);
        assertThat(block.getSortOrder()).isZero();
        assertThat(block.getStatus()).isEqualTo(ContentBlockStatus.ACTIVE);
    }

    @Test
    void sanitizesDangerousEnglishAndArabicRichTextBeforeStorage() {
        ContentBlock block = new ContentBlock(
                UUID.randomUUID(),
                "about",
                "<p onclick=\"steal()\">About</p><script>alert(1)</script>",
                "<p>عن إكال</p><img src=\"x\" onerror=\"steal()\"><iframe src=\"x\"></iframe>",
                ContentBlockType.RICH_TEXT,
                1);

        assertThat(block.getContentEn())
                .contains("About")
                .doesNotContainIgnoringCase("script", "onclick", "alert");
        assertThat(block.getContentAr())
                .contains("عن إكال")
                .doesNotContainIgnoringCase("onerror", "iframe", "steal");
    }

    @Test
    void persistenceCallbacksSanitizeDirectlyPopulatedContentFields() throws Exception {
        ContentBlock block = block(
                UUID.randomUUID(), "callback-test", "Safe", "آمن", 0);
        setField(block, "contentEn",
                "<p onclick=\"steal()\">Persisted English</p><script>alert(1)</script>");
        setField(block, "contentAr",
                "<p>محتوى عربي</p><iframe src=\"evil\"></iframe>");

        Method callback = ContentBlock.class.getDeclaredMethod("sanitizeContentForPersistence");
        callback.setAccessible(true);
        callback.invoke(block);

        assertThat(block.getContentEn())
                .contains("Persisted English")
                .doesNotContainIgnoringCase("onclick", "script", "alert");
        assertThat(block.getContentAr())
                .contains("محتوى عربي")
                .doesNotContainIgnoringCase("iframe", "evil");
        assertThat(callback.getAnnotation(PrePersist.class)).isNotNull();
        assertThat(callback.getAnnotation(PreUpdate.class)).isNotNull();
    }

    @Test
    void rejectsMissingFieldsContentSanitizedToBlankAndNegativeOrder() {
        UUID pageId = UUID.randomUUID();
        assertThatThrownBy(() -> block(null, "key", "English", "العربية", 0))
                .isInstanceOf(NullPointerException.class).hasMessage("pageId is required");
        assertThatThrownBy(() -> block(pageId, " ", "English", "العربية", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("blockKey is required");
        assertThatThrownBy(() -> block(pageId, "key", " ", "العربية", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("contentEn is required");
        assertThatThrownBy(() -> block(pageId, "key", "English", "<script>x</script>", 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("contentAr is required");
        assertThatThrownBy(() -> block(pageId, "key", "English", "العربية", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortOrder must be non-negative");
        assertThatThrownBy(() -> new ContentBlock(
                        pageId, "key", "English", "العربية", null, 0))
                .isInstanceOf(NullPointerException.class).hasMessage("type is required");
    }

    @Test
    void updatesSanitizedContentOrderingKeyAndStatus() {
        ContentBlock block = block(
                UUID.randomUUID(), "hero", "Welcome", "مرحباً", 0);

        block.updateContent(
                "<p>Updated<script>bad()</script></p>",
                "<p>محتوى محدث</p>",
                ContentBlockType.IMAGE_TEXT);
        block.renameKey("main-introduction");
        block.changeSortOrder(3);
        block.deactivate("temporarily hidden");

        assertThat(block.getContentEn()).contains("Updated").doesNotContain("script", "bad");
        assertThat(block.getContentAr()).contains("محتوى محدث");
        assertThat(block.getType()).isEqualTo(ContentBlockType.IMAGE_TEXT);
        assertThat(block.getBlockKey()).isEqualTo("main-introduction");
        assertThat(block.getSortOrder()).isEqualTo(3);
        assertThat(block.getStatus()).isEqualTo(ContentBlockStatus.INACTIVE);
        assertThatThrownBy(() -> block.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is required");
        block.activate();
        assertThat(block.getStatus()).isEqualTo(ContentBlockStatus.ACTIVE);
    }

    @Test
    void supportsFullNonnegativeSortOrderRangeAndRejectsInvalidReorderAtomically() {
        ContentBlock block = block(
                UUID.randomUUID(), "ordered-block", "English", "العربية", 1);

        block.changeSortOrder(Integer.MAX_VALUE);
        assertThat(block.getSortOrder()).isEqualTo(Integer.MAX_VALUE);

        assertThatThrownBy(() -> block.changeSortOrder(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortOrder must be non-negative");
        assertThat(block.getSortOrder()).isEqualTo(Integer.MAX_VALUE);
        assertThatThrownBy(() -> block.changeSortOrder(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("sortOrder is required");
        assertThat(block.getSortOrder()).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    void rejectedBilingualUpdateDoesNotPartiallyReplaceStoredContent() {
        ContentBlock block = block(
                UUID.randomUUID(), "introduction",
                "<p>Original English</p>", "<p>النص العربي الأصلي</p>", 0);

        assertThatThrownBy(() -> block.updateContent(
                        "<p>Changed English</p>",
                        "<script>unsafe()</script>",
                        ContentBlockType.RICH_TEXT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentAr is required");

        assertThat(block.getContentEn()).contains("Original English");
        assertThat(block.getContentAr()).contains("النص العربي الأصلي");
        assertThat(block.getType()).isEqualTo(ContentBlockType.RICH_TEXT);
    }

    @Test
    void usesSkbJpaMappingAndProtectedPersistenceConstructor() throws Exception {
        assertThat(ContentBlock.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(ContentBlock.class.getAnnotation(Table.class).name()).isEqualTo("content_blocks");
        Constructor<ContentBlock> constructor = ContentBlock.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("pageId", "page_id", false);
        assertField("blockKey", "block_key", false);
        assertField("contentEn", "content_en", false);
        assertField("contentAr", "content_ar", false);
        assertThat(field("contentEn").getAnnotation(Column.class).columnDefinition())
                .isEqualTo("TEXT");
        assertThat(field("contentAr").getAnnotation(Column.class).columnDefinition())
                .isEqualTo("TEXT");
        assertField("type", "type", false);
        assertField("sortOrder", "sort_order", false);
        assertField("status", "status", false);
        assertThat(field("type").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(ContentBlock.class.getAnnotation(Table.class).uniqueConstraints()[0].name())
                .isEqualTo("uk_content_blocks_page_block_key");
    }

    private static ContentBlock block(
            UUID pageId, String blockKey, String contentEn, String contentAr, Integer sortOrder) {
        return new ContentBlock(
                pageId, blockKey, contentEn, contentAr, ContentBlockType.RICH_TEXT, sortOrder);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return ContentBlock.class.getDeclaredField(name);
    }

    private static void setField(ContentBlock block, String name, String value) throws Exception {
        Field field = field(name);
        field.setAccessible(true);
        field.set(block, value);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
