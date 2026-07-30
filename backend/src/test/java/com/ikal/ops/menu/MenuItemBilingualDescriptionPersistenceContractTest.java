package com.ikal.ops.menu;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.CreateMenuItemCommand;
import com.ikal.ops.menu.dto.CreateMenuItemRequest;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.PublicMenuItemResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemCommand;
import com.ikal.ops.menu.dto.UpdateMenuItemRequest;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class MenuItemBilingualDescriptionPersistenceContractTest {

    @Test
    void menuItemMapsDescriptionsToExplicitRequiredLanguageColumns() throws Exception {
        assertTextColumn("descriptionEn", "description_en");
        assertTextColumn("descriptionAr", "description_ar");
    }

    @Test
    void menuItemSchemaCreatesAndConstrainsBothDescriptionColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V75__create_menu_items.sql"));

        assertThat(migration).contains("description_en TEXT NOT NULL",
                "description_ar TEXT NOT NULL",
                "ck_menu_items_description_en_not_blank",
                "CHECK (btrim(description_en) <> '')",
                "ck_menu_items_description_ar_not_blank",
                "CHECK (btrim(description_ar) <> '')");
    }

    @Test
    void requestCommandAndResponseContractsKeepBothDescriptions() {
        assertPair(CreateMenuItemRequest.class);
        assertPair(CreateMenuItemCommand.class);
        assertPair(UpdateMenuItemRequest.class);
        assertPair(UpdateMenuItemCommand.class);
        assertPair(MenuItemResponse.class);
        assertPair(PublicMenuItemResponse.class);
    }

    @Test
    void domainAndServiceRequireAndPropagateBothDescriptions() throws Exception {
        String domain = source("menu/domain/MenuItem.java");
        String service = source("menu/service/DefaultMenuItemManagementService.java");

        assertThat(domain).contains("descriptionEn = requireText",
                "descriptionAr = requireText", "descriptionEn is required",
                "descriptionAr is required");
        assertThat(service).contains("command.descriptionEn()", "command.descriptionAr()",
                "addIfChanged(fields, \"descriptionEn\"",
                "addIfChanged(fields, \"descriptionAr\"");
    }

    @Test
    void normalizedSearchIndexesArabicAndEnglishDescriptions() throws Exception {
        String domain = source("menu/domain/MenuItem.java");
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V84__add_menu_item_normalized_search_text.sql"));

        assertThat(domain).contains("descriptionAr + \" \" + descriptionEn");
        assertThat(migration).contains("description_ar", "description_en",
                "display_name_ar", "display_name_en");
    }

    private static void assertTextColumn(String fieldName, String columnName) throws Exception {
        Field field = MenuItem.class.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.columnDefinition()).isEqualTo("TEXT");
    }

    private static void assertPair(Class<?> type) {
        assertThat(Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()))
                .as(type.getSimpleName())
                .contains("descriptionEn", "descriptionAr");
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
