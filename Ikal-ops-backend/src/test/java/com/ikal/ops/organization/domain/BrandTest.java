package com.ikal.ops.organization.domain;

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
import org.junit.jupiter.api.Test;

class BrandTest {

    @Test
    void createsActiveBrandWithKnowledgeBaseFields() {
        UUID companyId = UUID.randomUUID();

        Brand brand = new Brand(
                companyId,
                " SH Hala ",
                " SH Hala AR ",
                " SHH ",
                BrandType.RESTAURANT);

        assertThat(brand.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(brand.belongsToIkalCompany(companyId)).isTrue();
        assertThat(brand.getNameEn()).isEqualTo("SH Hala");
        assertThat(brand.getNameAr()).isEqualTo("SH Hala AR");
        assertThat(brand.getBrandCode()).isEqualTo("SHH");
        assertThat(brand.getBrandType()).isEqualTo(BrandType.RESTAURANT);
        assertThat(brand.getPositioning()).isNull();
        assertThat(brand.getStatus()).isEqualTo(BrandStatus.ACTIVE);
    }

    @Test
    void requiresKnowledgeBaseConstructorFields() {
        UUID companyId = UUID.randomUUID();

        assertThatThrownBy(() -> new Brand(null, "English", "Arabic", "BRD", BrandType.RESTAURANT))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new Brand(companyId, " ", "Arabic", "BRD", BrandType.RESTAURANT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new Brand(companyId, "English", " ", "BRD", BrandType.RESTAURANT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new Brand(companyId, "English", "Arabic", " ", BrandType.RESTAURANT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("brandCode is required");
        assertThatThrownBy(() -> new Brand(companyId, "English", "Arabic", "BRD", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandType is required");
    }

    @Test
    void supportsKnowledgeBaseLifecycleMethods() {
        Brand brand = new Brand(
                UUID.randomUUID(),
                "SH Hala",
                "SH Hala AR",
                "SHH",
                BrandType.RESTAURANT);

        brand.deactivate("temporary closure");
        brand.rename("SH Hala Kitchen", "SH Hala Kitchen AR");
        brand.changePositioning(BrandPositioning.PREMIUM);
        brand.changeBrandType(BrandType.CLOUD);
        brand.updateDescription(" Premium Saudi food ", " Premium Saudi food AR ");

        assertThat(brand.getStatus()).isEqualTo(BrandStatus.INACTIVE);
        assertThat(brand.getNameEn()).isEqualTo("SH Hala Kitchen");
        assertThat(brand.getNameAr()).isEqualTo("SH Hala Kitchen AR");
        assertThat(brand.getPositioning()).isEqualTo(BrandPositioning.PREMIUM);
        assertThat(brand.getBrandType()).isEqualTo(BrandType.CLOUD);
        assertThat(brand.getDescriptionEn()).isEqualTo("Premium Saudi food");
        assertThat(brand.getDescriptionAr()).isEqualTo("Premium Saudi food AR");

        brand.activate();
        brand.updateDescription(" ", null);

        assertThat(brand.getStatus()).isEqualTo(BrandStatus.ACTIVE);
        assertThat(brand.getDescriptionEn()).isNull();
        assertThat(brand.getDescriptionAr()).isNull();
    }

    @Test
    void validatesLifecycleInputs() {
        Brand brand = new Brand(
                UUID.randomUUID(),
                "SH Hala",
                "SH Hala AR",
                "SHH",
                BrandType.RESTAURANT);

        assertThatThrownBy(() -> brand.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        assertThatThrownBy(() -> brand.rename(" ", "Arabic"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> brand.rename("English", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> brand.changeBrandType(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandType is required");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(Brand.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Brand.class.getAnnotation(Table.class).name()).isEqualTo("brands");

        Constructor<Brand> constructor = Brand.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("brandCode", "brand_code", false);
        assertField("brandType", "brand_type", false);
        assertField("positioning", "positioning", true);
        assertField("descriptionEn", "description_en", true);
        assertField("descriptionAr", "description_ar", true);
        assertField("status", "status", false);

        assertThat(field("brandType").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(field("positioning").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Brand.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
