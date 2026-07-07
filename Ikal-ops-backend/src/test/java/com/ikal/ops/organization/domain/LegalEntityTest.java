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

class LegalEntityTest {

    @Test
    void createsActiveLegalEntityWithKnowledgeBaseDefaults() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();

        LegalEntity legalEntity = new LegalEntity(
                companyId,
                brandId,
                " SH Hala Company ",
                " SH Hala Arabic ",
                " CR-100 ");

        assertThat(legalEntity.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(legalEntity.getBrandId()).isEqualTo(brandId);
        assertThat(legalEntity.belongsToIkalCompany(companyId)).isTrue();
        assertThat(legalEntity.belongsToBrand(brandId)).isTrue();
        assertThat(legalEntity.getLegalNameEn()).isEqualTo("SH Hala Company");
        assertThat(legalEntity.getLegalNameAr()).isEqualTo("SH Hala Arabic");
        assertThat(legalEntity.getCommercialRegistrationNumber()).isEqualTo("CR-100");
        assertThat(legalEntity.getCountryCode()).isEqualTo("SA");
        assertThat(legalEntity.getStatus()).isEqualTo(LegalEntityStatus.ACTIVE);
    }

    @Test
    void requiresKnowledgeBaseCoreFields() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();

        assertThatThrownBy(() -> new LegalEntity(null, brandId, "English", "Arabic", "CR-100"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new LegalEntity(companyId, null, "English", "Arabic", "CR-100"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandId is required");
        assertThatThrownBy(() -> new LegalEntity(companyId, brandId, " ", "Arabic", "CR-100"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameEn is required");
        assertThatThrownBy(() -> new LegalEntity(companyId, brandId, "English", " ", "CR-100"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameAr is required");
        assertThatThrownBy(() -> new LegalEntity(companyId, brandId, "English", "Arabic", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("commercialRegistrationNumber is required");
    }

    @Test
    void supportsKnowledgeBaseLifecycleMethods() {
        LegalEntity legalEntity = new LegalEntity(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SH Hala Company",
                "SH Hala Arabic",
                "CR-100");

        legalEntity.suspend("license renewal");
        legalEntity.rename("SH Hala Trading", "SH Hala Trading AR");
        legalEntity.updateVatNumber(" VAT-123 ");
        legalEntity.updateNationalAddress(" Riyadh 123 ");
        legalEntity.changeCity(" Riyadh ");
        legalEntity.changeCountryCode(" ae ");

        assertThat(legalEntity.getStatus()).isEqualTo(LegalEntityStatus.SUSPENDED);
        assertThat(legalEntity.getLegalNameEn()).isEqualTo("SH Hala Trading");
        assertThat(legalEntity.getLegalNameAr()).isEqualTo("SH Hala Trading AR");
        assertThat(legalEntity.getVatRegistrationNumber()).isEqualTo("VAT-123");
        assertThat(legalEntity.getNationalAddress()).isEqualTo("Riyadh 123");
        assertThat(legalEntity.getCity()).isEqualTo("Riyadh");
        assertThat(legalEntity.getCountryCode()).isEqualTo("AE");

        legalEntity.activate();
        legalEntity.updateVatNumber(" ");
        legalEntity.updateNationalAddress(null);

        assertThat(legalEntity.getStatus()).isEqualTo(LegalEntityStatus.ACTIVE);
        assertThat(legalEntity.getVatRegistrationNumber()).isNull();
        assertThat(legalEntity.getNationalAddress()).isNull();
    }

    @Test
    void validatesLifecycleInputs() {
        LegalEntity legalEntity = new LegalEntity(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SH Hala Company",
                "SH Hala Arabic",
                "CR-100");

        assertThatThrownBy(() -> legalEntity.suspend(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        assertThatThrownBy(() -> legalEntity.rename(" ", "Arabic"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameEn is required");
        assertThatThrownBy(() -> legalEntity.rename("English", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameAr is required");
        assertThatThrownBy(() -> legalEntity.changeCountryCode("SAU"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("countryCode must be a 2-letter ISO code");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(LegalEntity.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(LegalEntity.class.getAnnotation(Table.class).name()).isEqualTo("legal_entities");

        Constructor<LegalEntity> constructor = LegalEntity.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("brandId", "brand_id", false);
        assertField("legalNameEn", "legal_name_en", false);
        assertField("legalNameAr", "legal_name_ar", false);
        assertField("commercialRegistrationNumber", "commercial_registration_number", false);
        assertField("vatRegistrationNumber", "vat_registration_number", true);
        assertField("nationalAddress", "national_address", true);
        assertField("city", "city", true);
        assertField("countryCode", "country_code", false);
        assertField("status", "status", false);

        Enumerated enumerated = field("status").getAnnotation(Enumerated.class);
        assertThat(enumerated).isNotNull();
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return LegalEntity.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
