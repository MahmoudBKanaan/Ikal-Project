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
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class BannerTest {

    @Test
    void createsActiveGlobalBannerWithBilingualTitles() {
        Banner banner = new Banner(
                null, "  Welcome to Ikal  ", "  مرحباً بكم في إكال  ",
                "file-banner-home", "/brands");

        assertThat(banner.getBrandId()).isNull();
        assertThat(banner.getTitleEn()).isEqualTo("Welcome to Ikal");
        assertThat(banner.getTitleAr()).isEqualTo("مرحباً بكم في إكال");
        assertThat(banner.getImageFileId()).isEqualTo("file-banner-home");
        assertThat(banner.getTargetUrl()).isEqualTo("/brands");
        assertThat(banner.getStatus()).isEqualTo(BannerStatus.ACTIVE);
    }

    @Test
    void createsBrandScopedBannerAndAllowsHttpsTarget() {
        UUID brandId = UUID.randomUUID();
        Banner banner = new Banner(
                brandId, "Order now", "اطلب الآن", "file-cheesypal-hero",
                "https://ikal.sa/brands/cheesypal");

        assertThat(banner.getBrandId()).isEqualTo(brandId);
        assertThat(banner.getTargetUrl()).isEqualTo("https://ikal.sa/brands/cheesypal");
    }

    @Test
    void validatesRequiredFieldsAndRejectsUnsafeTargetUrlsAndTitles() {
        assertThatThrownBy(() -> new Banner(null, " ", "العنوان", "file-1", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleEn is required");
        assertThatThrownBy(() -> new Banner(null, "Title", " ", "file-1", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleAr is required");
        assertThatThrownBy(() -> new Banner(null, "Title", "العنوان", " ", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("imageFileId is required");
        assertThatThrownBy(() -> new Banner(
                        null, "<script>alert(1)</script>", "العنوان", "file-1", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleEn is invalid");
        assertThatThrownBy(() -> new Banner(
                        null, "Title", "العنوان", "file-1", "javascript:alert(1)"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("targetUrl is invalid");
        assertThatThrownBy(() -> new Banner(
                        null, "Title", "العنوان", "file-1", "//evil.example/path"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("targetUrl is invalid");
    }

    @Test
    void enforcesDatabaseLengthForEnglishAndArabicBannerTitles() {
        Banner banner = new Banner(
                null, "E".repeat(255), "ع".repeat(255), "file-1", null);

        assertThat(banner.getTitleEn()).hasSize(255);
        assertThat(banner.getTitleAr()).hasSize(255);
        assertThatThrownBy(() -> new Banner(
                        null, "E".repeat(256), "عنوان", "file-1", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleEn is invalid");
        assertThatThrownBy(() -> new Banner(
                        null, "Title", "ع".repeat(256), "file-1", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleAr is invalid");
    }

    @Test
    void rejectedBilingualUpdateDoesNotPartiallyChangeBannerMetadata() {
        UUID originalBrandId = UUID.randomUUID();
        Banner banner = new Banner(
                originalBrandId, "Original", "العنوان الأصلي", "file-1", "/original");

        assertThatThrownBy(() -> banner.update(
                        UUID.randomUUID(), "Changed", "ع".repeat(256), "file-2", "/changed"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleAr is invalid");

        assertThat(banner.getBrandId()).isEqualTo(originalBrandId);
        assertThat(banner.getTitleEn()).isEqualTo("Original");
        assertThat(banner.getTitleAr()).isEqualTo("العنوان الأصلي");
        assertThat(banner.getImageFileId()).isEqualTo("file-1");
        assertThat(banner.getTargetUrl()).isEqualTo("/original");
    }

    @Test
    void updatesAllEditableMetadataAndControlsLifecycle() {
        Banner banner = new Banner(
                null, "Welcome", "مرحباً", "file-1", null);
        UUID brandId = UUID.randomUUID();

        banner.update(
                brandId, "Summer menu", "قائمة الصيف", "file-2", "/menu/summer");
        banner.deactivate("campaign ended");

        assertThat(banner.getBrandId()).isEqualTo(brandId);
        assertThat(banner.getTitleEn()).isEqualTo("Summer menu");
        assertThat(banner.getTitleAr()).isEqualTo("قائمة الصيف");
        assertThat(banner.getImageFileId()).isEqualTo("file-2");
        assertThat(banner.getTargetUrl()).isEqualTo("/menu/summer");
        assertThat(banner.getStatus()).isEqualTo(BannerStatus.INACTIVE);
        assertThatThrownBy(() -> banner.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is required");
        banner.activate();
        assertThat(banner.getStatus()).isEqualTo(BannerStatus.ACTIVE);
    }

    @Test
    void usesSkbJpaMappingAndProtectedPersistenceConstructor() throws Exception {
        assertThat(Banner.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Banner.class.getAnnotation(Table.class).name()).isEqualTo("banners");
        Constructor<Banner> constructor = Banner.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("brandId", "brand_id", true);
        assertField("titleEn", "title_en", false);
        assertField("titleAr", "title_ar", false);
        assertThat(field("titleEn").getAnnotation(Column.class).length()).isEqualTo(255);
        assertThat(field("titleAr").getAnnotation(Column.class).length()).isEqualTo(255);
        assertField("imageFileId", "image_file_id", false);
        assertField("targetUrl", "target_url", true);
        assertField("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Banner.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
