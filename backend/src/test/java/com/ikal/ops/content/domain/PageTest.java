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
class PageTest {

    @Test
    void createsDraftBilingualPageWithNormalizedSlug() {
        Page page = new Page("  About-Us  ", "  About us  ", "  من نحن  ", PageType.ABOUT);

        assertThat(page.getSlug()).isEqualTo("about-us");
        assertThat(page.getTitleEn()).isEqualTo("About us");
        assertThat(page.getTitleAr()).isEqualTo("من نحن");
        assertThat(page.getPageType()).isEqualTo(PageType.ABOUT);
        assertThat(page.getStatus()).isEqualTo(PageStatus.DRAFT);
        assertThat(page.getPublishedAt()).isNull();
    }

    @Test
    void maintainsArabicSearchTextSeparatelyFromDisplayedTitles() {
        Page page = new Page("about", "About", "مِنْ نَحــن", PageType.ABOUT);

        assertThat(page.getTitleAr()).isEqualTo("مِنْ نَحــن");
        assertThat(page.getNormalizedSearchText()).contains("من نحن", "about");

        page.update("services", "Services", "خَدَمــاتُنا", PageType.SERVICES);

        assertThat(page.getTitleAr()).isEqualTo("خَدَمــاتُنا");
        assertThat(page.getNormalizedSearchText()).contains("خدماتنا", "services");
        assertThat(page.getNormalizedSearchText()).doesNotContain("من نحن");
    }

    @Test
    void exposesCanonicalSlugNormalizationForPublicLookup() {
        assertThat(Page.normalizeSlug("  ABOUT-US  ")).isEqualTo("about-us");
        assertThatThrownBy(() -> Page.normalizeSlug("about us"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("slug is invalid");
    }

    @Test
    void requiresValidSlugBilingualTitlesAndPageType() {
        assertThatThrownBy(() -> new Page(" ", "About", "من نحن", PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("slug is required");
        assertThatThrownBy(() -> new Page("about us", "About", "من نحن", PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("slug is invalid");
        assertThatThrownBy(() -> new Page("about", " ", "من نحن", PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleEn is required");
        assertThatThrownBy(() -> new Page("about", "About", " ", PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleAr is required");
        assertThatThrownBy(() -> new Page("about", "About", "من نحن", null))
                .isInstanceOf(NullPointerException.class).hasMessage("pageType is required");
    }

    @Test
    void enforcesDatabaseLengthForBothBilingualTitleFields() {
        String maximumEnglishTitle = "E".repeat(255);
        String maximumArabicTitle = "ع".repeat(255);

        Page page = new Page(
                "maximum-title", maximumEnglishTitle, maximumArabicTitle, PageType.ABOUT);

        assertThat(page.getTitleEn()).hasSize(255);
        assertThat(page.getTitleAr()).hasSize(255);
        assertThatThrownBy(() -> new Page(
                        "english-too-long", "E".repeat(256), "عنوان", PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleEn is invalid");
        assertThatThrownBy(() -> new Page(
                        "arabic-too-long", "Title", "ع".repeat(256), PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleAr is invalid");
    }

    @Test
    void invalidBilingualUpdateDoesNotPartiallyChangeExistingTitles() {
        Page page = new Page("about", "About", "من نحن", PageType.ABOUT);

        assertThatThrownBy(() -> page.update(
                        "updated-about", "Changed", "ع".repeat(256), PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleAr is invalid");

        assertThat(page.getSlug()).isEqualTo("about");
        assertThat(page.getTitleEn()).isEqualTo("About");
        assertThat(page.getTitleAr()).isEqualTo("من نحن");
    }

    @Test
    void updatesBilingualMetadataAndControlsPublicationLifecycle() {
        Page page = new Page("about", "About", "من نحن", PageType.ABOUT);
        Instant publicationTime = Instant.parse("2026-07-14T12:00:00Z");

        page.update("our-services", "Our services", "خدماتنا", PageType.SERVICES);
        page.publish(publicationTime);

        assertThat(page.getSlug()).isEqualTo("our-services");
        assertThat(page.getTitleEn()).isEqualTo("Our services");
        assertThat(page.getTitleAr()).isEqualTo("خدماتنا");
        assertThat(page.getPageType()).isEqualTo(PageType.SERVICES);
        assertThat(page.getStatus()).isEqualTo(PageStatus.PUBLISHED);
        assertThat(page.getPublishedAt()).isEqualTo(publicationTime);

        page.archive();
        assertThat(page.getStatus()).isEqualTo(PageStatus.ARCHIVED);
        assertThat(page.getPublishedAt()).isEqualTo(publicationTime);
        assertThatThrownBy(() -> page.publish(publicationTime.plusSeconds(60)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Page cannot transition from ARCHIVED to PUBLISHED");

        page.moveToDraft();
        assertThat(page.getStatus()).isEqualTo(PageStatus.DRAFT);
        assertThat(page.getPublishedAt()).isNull();
    }

    @Test
    void nullPublicationTimeDoesNotMutateDraftState() {
        Page page = new Page("contact", "Contact", "تواصل معنا", PageType.CONTACT);

        assertThatThrownBy(() -> page.publish(null))
                .isInstanceOf(NullPointerException.class).hasMessage("publishedAt is required");
        assertThat(page.getStatus()).isEqualTo(PageStatus.DRAFT);
        assertThat(page.getPublishedAt()).isNull();
    }

    @Test
    void definesExactSkbPageTypes() {
        assertThat(PageType.values()).extracting(Enum::name).containsExactly(
                "HOME", "ABOUT", "BRANDS", "SERVICES", "CONTACT", "CAREERS", "FAQ",
                "PRIVACY_POLICY", "TERMS", "COOKIE_POLICY", "REFUND_POLICY",
                "DELIVERY_POLICY");
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(Page.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Page.class.getAnnotation(Table.class).name()).isEqualTo("pages");
        Constructor<Page> constructor = Page.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("slug", "slug", false);
        assertField("titleEn", "title_en", false);
        assertField("titleAr", "title_ar", false);
        assertThat(field("titleEn").getAnnotation(Column.class).length()).isEqualTo(255);
        assertThat(field("titleAr").getAnnotation(Column.class).length()).isEqualTo(255);
        assertField("pageType", "page_type", false);
        assertField("status", "status", false);
        assertField("publishedAt", "published_at", true);
        assertThat(field("pageType").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Page.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
