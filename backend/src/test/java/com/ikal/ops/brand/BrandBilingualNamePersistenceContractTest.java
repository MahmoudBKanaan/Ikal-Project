package com.ikal.ops.brand;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.dto.BrandResponse;
import com.ikal.ops.brand.dto.CreateBrandRequest;
import com.ikal.ops.brand.dto.UpdateBrandRequest;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class BrandBilingualNamePersistenceContractTest {

    @Test
    void brandMapsEnglishAndArabicNamesToExplicitRequiredColumns() throws Exception {
        assertColumn("nameEn", "name_en");
        assertColumn("nameAr", "name_ar");
    }

    @Test
    void brandSchemaCreatesAndConstrainsBothNameColumns() throws Exception {
        String foundation = migration("V1__create_foundation_tables.sql");
        String constraints = migration("V3__add_foundation_database_constraints.sql");

        assertThat(foundation).contains("CREATE TABLE brands", "name_en VARCHAR(255) NOT NULL",
                "name_ar VARCHAR(255) NOT NULL");
        assertThat(constraints).contains("ck_brands_name_en_not_blank",
                "CHECK (btrim(name_en) <> '')", "ck_brands_name_ar_not_blank",
                "CHECK (btrim(name_ar) <> '')");
    }

    @Test
    void createUpdateAndResponseContractsNeverCollapseBrandNames() {
        assertThat(componentNames(CreateBrandRequest.class)).contains("nameEn", "nameAr");
        assertThat(componentNames(UpdateBrandRequest.class)).contains("nameEn", "nameAr");
        assertThat(componentNames(BrandResponse.class)).contains("nameEn", "nameAr");
    }

    @Test
    void brandServiceAndSearchPreserveBothLanguageValues() throws Exception {
        String service = source("brand/service/DefaultBrandService.java");
        String repository = source("brand/repository/BrandRepository.java");
        String domain = source("brand/domain/Brand.java");

        assertThat(service).contains("command.nameEn()", "command.nameAr()",
                "brand.rename(command.nameEn(), command.nameAr())");
        assertThat(repository).contains("brand.normalizedSearchText");
        assertThat(domain).contains("nameEn = requireText", "nameAr = requireText",
                "nameEn is required", "nameAr is required",
                "ArabicSearchNormalizer.normalizeBilingualName(nameAr, nameEn)");
    }

    private static void assertColumn(String fieldName, String columnName) throws Exception {
        Field field = Brand.class.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static String migration(String filename) throws Exception {
        return Files.readString(Path.of("src", "main", "resources", "db", "migration", filename));
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
