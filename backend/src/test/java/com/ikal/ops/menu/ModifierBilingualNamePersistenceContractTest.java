package com.ikal.ops.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.dto.ModifierResponse;
import com.ikal.ops.menu.dto.PublicModifierResponse;
import com.ikal.ops.menu.dto.ValidatedModifier;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ModifierBilingualNamePersistenceContractTest {

    @Test
    void modifierMapsNamesToExplicitRequiredLanguageColumns() throws Exception {
        assertColumn("nameEn", "name_en");
        assertColumn("nameAr", "name_ar");
    }

    @Test
    void modifierSchemaCreatesAndConstrainsBothNameColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V78__create_modifiers.sql"));

        assertThat(migration).contains("CREATE TABLE modifiers",
                "name_en VARCHAR(255) NOT NULL", "name_ar VARCHAR(255) NOT NULL",
                "ck_modifiers_name_en_not_blank", "CHECK (btrim(name_en) <> '')",
                "ck_modifiers_name_ar_not_blank", "CHECK (btrim(name_ar) <> '')");
    }

    @Test
    void constructorAndRenameRequireAndPreserveBothLanguages() {
        Modifier modifier = new Modifier(
                UUID.randomUUID(), "Extra cheese", "جبنة إضافية", new BigDecimal("2.50"));

        assertThat(modifier.getNameEn()).isEqualTo("Extra cheese");
        assertThat(modifier.getNameAr()).isEqualTo("جبنة إضافية");
        modifier.rename("Double cheese", "جبنة مضاعفة");
        assertThat(modifier.getNameEn()).isEqualTo("Double cheese");
        assertThat(modifier.getNameAr()).isEqualTo("جبنة مضاعفة");

        assertThatThrownBy(() -> new Modifier(
                UUID.randomUUID(), "Extra cheese", " ", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> modifier.rename(" ", "جبنة"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
    }

    @Test
    void managementPublicAndValidationContractsExposeBothNames() {
        assertPair(ModifierResponse.class);
        assertPair(PublicModifierResponse.class);
        assertPair(ValidatedModifier.class);
    }

    @Test
    void validationSearchAndOrderCreationCarryBothNames() throws Exception {
        String validation = source("menu/service/DefaultModifierValidationService.java");
        String repository = source("menu/repository/ModifierRepository.java");
        String creation = source("order/service/DefaultOrderCreationService.java");
        String snapshot = source("order/domain/OrderItemModifier.java");

        assertThat(validation).contains("modifier.getNameEn()", "modifier.getNameAr()");
        assertThat(repository).contains("modifier.nameEn", "modifier.nameAr");
        assertThat(creation).contains("modifier.nameEn()", "modifier.nameAr()");
        assertThat(snapshot).contains("modifierNameSnapshotEn", "modifierNameSnapshotAr",
                "modifier_name_snapshot_en", "modifier_name_snapshot_ar");
    }

    private static void assertColumn(String fieldName, String columnName) throws Exception {
        Field field = Modifier.class.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
    }

    private static void assertPair(Class<?> type) {
        assertThat(Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()))
                .as(type.getSimpleName())
                .contains("nameEn", "nameAr");
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
