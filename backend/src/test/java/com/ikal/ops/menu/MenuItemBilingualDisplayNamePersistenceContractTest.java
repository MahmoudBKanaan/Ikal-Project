package com.ikal.ops.menu;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.CreateMenuItemRequest;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.PublicMenuItemResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemRequest;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class MenuItemBilingualDisplayNamePersistenceContractTest {

    @Test
    void menuItemMapsDisplayNamesToExplicitRequiredLanguageColumns() throws Exception {
        assertColumn("displayNameEn", "display_name_en");
        assertColumn("displayNameAr", "display_name_ar");
    }

    @Test
    void menuItemSchemaCreatesAndConstrainsBothDisplayNameColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V75__create_menu_items.sql"));

        assertThat(migration).contains("CREATE TABLE menu_items",
                "display_name_en VARCHAR(255) NOT NULL",
                "display_name_ar VARCHAR(255) NOT NULL",
                "ck_menu_items_display_name_en_not_blank",
                "CHECK (btrim(display_name_en) <> '')",
                "ck_menu_items_display_name_ar_not_blank",
                "CHECK (btrim(display_name_ar) <> '')");
    }

    @Test
    void createUpdateManagementAndPublicContractsKeepBothDisplayNames() {
        assertThat(componentNames(CreateMenuItemRequest.class))
                .contains("displayNameEn", "displayNameAr");
        assertThat(componentNames(UpdateMenuItemRequest.class))
                .contains("displayNameEn", "displayNameAr");
        assertThat(componentNames(MenuItemResponse.class))
                .contains("displayNameEn", "displayNameAr");
        assertThat(componentNames(PublicMenuItemResponse.class))
                .contains("displayNameEn", "displayNameAr");
    }

    @Test
    void domainServiceAndRepositoryPreserveAndSearchBothDisplayNames() throws Exception {
        String domain = source("menu/domain/MenuItem.java");
        String service = source("menu/service/DefaultMenuItemManagementService.java");
        String repository = source("menu/repository/MenuItemRepository.java");

        assertThat(domain).contains(
                "displayNameEn = requireText", "displayNameAr = requireText",
                "displayNameEn is required", "displayNameAr is required",
                "ArabicSearchNormalizer.normalizeForSearch(",
                "displayNameAr + \" \" + displayNameEn");
        assertThat(service).contains("command.displayNameEn()", "command.displayNameAr()",
                "item.updateDisplay(");
        assertThat(repository).contains("item.normalizedSearchText");
    }

    @Test
    void orderCreationSnapshotsBothMenuItemDisplayNames() throws Exception {
        String creation = source("order/service/DefaultOrderCreationService.java");
        String item = source("order/domain/OrderItem.java");

        assertThat(creation).contains("getDisplayNameEn()", "getDisplayNameAr()");
        assertThat(item).contains("itemNameSnapshotEn", "itemNameSnapshotAr",
                "item_name_snapshot_en", "item_name_snapshot_ar");
    }

    private static void assertColumn(String fieldName, String columnName) throws Exception {
        Field field = MenuItem.class.getDeclaredField(fieldName);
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
