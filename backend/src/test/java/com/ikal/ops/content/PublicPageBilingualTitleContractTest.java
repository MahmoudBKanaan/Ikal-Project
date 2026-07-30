package com.ikal.ops.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageType;
import com.ikal.ops.content.dto.ContentManagementDtos;
import com.ikal.ops.content.dto.PublicPageResponse;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class PublicPageBilingualTitleContractTest {

    @Test
    void pageMapsTitlesToExplicitRequiredLanguageColumns() throws Exception {
        assertColumn("titleEn", "title_en");
        assertColumn("titleAr", "title_ar");
    }

    @Test
    void pageSchemaCreatesAndConstrainsBothTitleColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V93__create_content_pages.sql"));

        assertThat(migration).contains("title_en VARCHAR(255) NOT NULL",
                "title_ar VARCHAR(255) NOT NULL", "ck_pages_title_en_not_blank",
                "CHECK (btrim(title_en) <> '')", "ck_pages_title_ar_not_blank",
                "CHECK (btrim(title_ar) <> '')");
    }

    @Test
    void pageCreationAndUpdateRequireBothTitles() {
        Page page = new Page("about-us", "About us", "من نحن", PageType.ABOUT);

        assertThat(page.getTitleEn()).isEqualTo("About us");
        assertThat(page.getTitleAr()).isEqualTo("من نحن");
        page.update("about", "About", "عن الشركة", PageType.ABOUT);
        assertThat(page.getTitleEn()).isEqualTo("About");
        assertThat(page.getTitleAr()).isEqualTo("عن الشركة");

        assertThatThrownBy(() -> new Page("about", "About", " ", PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleAr is required");
        assertThatThrownBy(() -> page.update("about", " ", "عن الشركة", PageType.ABOUT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleEn is required");
    }

    @Test
    void publicLocaleResolutionSupportsArabicAndEnglishTitles() {
        String titleEn = "About us";
        String titleAr = "من نحن";

        assertThat(LocalizedDisplayFieldResolver.displayTitle(titleAr, titleEn, "en-SA"))
                .isEqualTo(titleEn);
        assertThat(LocalizedDisplayFieldResolver.displayTitle(titleAr, titleEn, "ar-SA"))
                .isEqualTo(titleAr);
    }

    @Test
    void managementKeepsBothTitlesWhilePublicResponseIsSafelyLocalized() throws Exception {
        assertThat(componentNames(ContentManagementDtos.PageRequest.class))
                .contains("titleEn", "titleAr");
        assertThat(componentNames(ContentManagementDtos.PageResponse.class))
                .contains("titleEn", "titleAr");
        assertThat(componentNames(PublicPageResponse.class))
                .contains("title")
                .doesNotContain("titleEn", "titleAr");

        String query = source("content/service/PublicPageQueryService.java");
        assertThat(query).contains("page.getTitleAr()", "page.getTitleEn()",
                "LocalizedDisplayFieldResolver.displayTitle");
    }

    private static void assertColumn(String fieldName, String columnName) throws Exception {
        Field field = Page.class.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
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
