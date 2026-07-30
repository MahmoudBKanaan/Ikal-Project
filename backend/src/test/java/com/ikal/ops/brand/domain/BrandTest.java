package com.ikal.ops.brand.domain;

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
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BrandTest {

    @Test
    void definesKnowledgeBaseBrandTypes() {
        assertThat(Set.of(BrandType.values()))
                .contains(
                        BrandType.DRIVE_THROUGH_CAFE,
                        BrandType.TRADITIONAL_KITCHEN,
                        BrandType.CASUAL_FAST_FOOD,
                        BrandType.ONLINE_ORDERING_RESTAURANT,
                        BrandType.GENERAL_RESTAURANT);
    }

    @Test
    void definesDataDrivenBrandPositioning() {
        assertThat(Set.of(BrandPositioning.values()))
                .containsExactlyInAnyOrder(
                        BrandPositioning.CORE,
                        BrandPositioning.VALUE,
                        BrandPositioning.PREMIUM);
    }

    @Test
    void createsActiveBrandWithKnowledgeBaseFields() {
        UUID companyId = UUID.randomUUID();

        Brand brand = new Brand(
                companyId,
                " SH Hala ",
                " SH Hala AR ",
                " SHH ",
                BrandType.GENERAL_RESTAURANT);

        assertThat(brand.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(brand.belongsToIkalCompany(companyId)).isTrue();
        assertThat(brand.getNameEn()).isEqualTo("SH Hala");
        assertThat(brand.getNameAr()).isEqualTo("SH Hala AR");
        assertThat(brand.getBrandCode()).isEqualTo("SHH");
        assertThat(brand.getBrandType()).isEqualTo(BrandType.GENERAL_RESTAURANT);
        assertThat(brand.getPositioning()).isNull();
        assertThat(brand.getStatus()).isEqualTo(BrandStatus.ACTIVE);
        // Add nullable legal_entity_id to brands — default is null (no LE required).
        assertThat(brand.getLegalEntityId()).isNull();
    }

    @Test
    void supportsNullableLegalEntityId() {
        // Ensure a brand can exist without legal entity data; can link when needed.
        Brand brand = new Brand(
                UUID.randomUUID(),
                "SH Hala",
                "SH Hala AR",
                "SHH",
                BrandType.RESTAURANT);
        UUID legalEntityId = UUID.randomUUID();

        assertThat(brand.getLegalEntityId()).isNull();
        assertThat(brand.hasNoLegalEntityData()).isTrue();
        assertThat(brand.isLinkedToLegalEntity()).isFalse();
        brand.assignLegalEntity(legalEntityId);
        assertThat(brand.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(brand.hasNoLegalEntityData()).isFalse();
        assertThat(brand.isLinkedToLegalEntity()).isTrue();
        assertThat(brand.belongsToLegalEntity(legalEntityId)).isTrue();
        brand.clearLegalEntity();
        assertThat(brand.getLegalEntityId()).isNull();
        assertThat(brand.hasNoLegalEntityData()).isTrue();
        assertThat(brand.isLinkedToLegalEntity()).isFalse();
        brand.assignLegalEntity(null);
        assertThat(brand.getLegalEntityId()).isNull();
    }

    @Test
    void brandCanExistWithoutLegalEntityData_throughLifecycle() {
        // Ensure a brand can exist without legal entity data.
        Brand brand = new Brand(
                UUID.randomUUID(),
                "CheesyPal",
                "تشيزي بال",
                "CHEESY",
                BrandType.RESTAURANT);

        assertThat(brand.hasNoLegalEntityData()).isTrue();
        brand.deactivate("maintenance");
        brand.activate();
        brand.rename("CheesyPal Plus", "تشيزي بال بلس");
        brand.changeBrandType(BrandType.CLOUD);
        assertThat(brand.hasNoLegalEntityData()).isTrue();
        assertThat(brand.getStatus()).isEqualTo(BrandStatus.ACTIVE);
    }

    @Test
    void oneLegalEntityCanOwnMultipleBrands_noOneToOneEnforcement() {
        // Ensure one legal entity can own multiple brands.
        UUID companyId = UUID.randomUUID();
        UUID sharedLegalEntityId = UUID.randomUUID();
        Brand first = new Brand(companyId, "CheesyPal", "تشيزي بال", "CHEESY", BrandType.RESTAURANT);
        Brand second = new Brand(companyId, "Luqma", "لقمة", "LUQMA", BrandType.CLOUD);

        first.assignLegalEntity(sharedLegalEntityId);
        second.assignLegalEntity(sharedLegalEntityId);

        assertThat(first.belongsToLegalEntity(sharedLegalEntityId)).isTrue();
        assertThat(second.belongsToLegalEntity(sharedLegalEntityId)).isTrue();
        assertThat(first.getLegalEntityId()).isEqualTo(second.getLegalEntityId());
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
        assertThatThrownBy(() -> brand.changeStatus(null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target status is required");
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
    void enforcesActiveAndInactiveStatusLifecycle() {
        Brand brand = new Brand(
                UUID.randomUUID(),
                "CheesyPal",
                "تشيزي بال",
                "CHEESYPAL",
                BrandType.CASUAL_FAST_FOOD);

        assertThat(BrandStatus.ACTIVE.canTransitionTo(BrandStatus.INACTIVE)).isTrue();
        assertThat(BrandStatus.INACTIVE.canTransitionTo(BrandStatus.ACTIVE)).isTrue();
        assertThat(BrandStatus.ACTIVE.canTransitionTo(BrandStatus.ACTIVE)).isFalse();
        assertThat(BrandStatus.INACTIVE.canTransitionTo(BrandStatus.INACTIVE)).isFalse();
        assertThat(BrandStatus.ACTIVE.canTransitionTo(null)).isFalse();

        brand.changeStatus(BrandStatus.INACTIVE, "temporarily unavailable");
        assertThat(brand.getStatus()).isEqualTo(BrandStatus.INACTIVE);

        brand.changeStatus(BrandStatus.INACTIVE, "still unavailable");
        assertThat(brand.getStatus()).isEqualTo(BrandStatus.INACTIVE);

        brand.changeStatus(BrandStatus.ACTIVE, null);
        assertThat(brand.getStatus()).isEqualTo(BrandStatus.ACTIVE);

        brand.changeStatus(BrandStatus.ACTIVE, null);
        assertThat(brand.getStatus()).isEqualTo(BrandStatus.ACTIVE);
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(Brand.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Brand.class.getAnnotation(Table.class).name()).isEqualTo("brands");

        Constructor<Brand> constructor = Brand.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        // Add nullable legal_entity_id to brands (SKB §18.3 / V27).
        assertField("legalEntityId", "legal_entity_id", true);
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
