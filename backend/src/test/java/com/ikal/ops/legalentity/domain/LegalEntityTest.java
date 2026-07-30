package com.ikal.ops.legalentity.domain;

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
        // brandId is optional — null must not fail construction (SKB §1.3)
        assertThatThrownBy(() -> new LegalEntity(companyId, brandId, " ", "Arabic", "CR-100"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameEn is required");
        assertThatThrownBy(() -> new LegalEntity(companyId, brandId, "English", " ", "CR-100"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameAr is required");
        LegalEntity withoutCr = new LegalEntity(companyId, brandId, "English", "Arabic", " ");
        assertThat(withoutCr.getCommercialRegistrationNumber()).isNull();
    }

    @Test
    void allowsNullBrandId_brandIdIsNotMandatory() {
        // Ensure legal_entities has no mandatory brand relationship.
        UUID companyId = UUID.randomUUID();

        LegalEntity withoutBrand = new LegalEntity(
                companyId, null, "Independent Legal Entity", "كيان مستقل", "CR-NO-BRAND");
        LegalEntity viaFactory = new LegalEntity(
                companyId, "Independent Legal Entity 2", "كيان مستقل 2", "CR-NO-BRAND-2");

        assertThat(withoutBrand.getBrandId()).isNull();
        assertThat(withoutBrand.hasNoBrandLink()).isTrue();
        assertThat(withoutBrand.belongsToBrand(UUID.randomUUID())).isFalse();
        assertThat(viaFactory.getBrandId()).isNull();
        assertThat(viaFactory.hasNoBrandLink()).isTrue();
        assertThat(viaFactory.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(viaFactory.getStatus()).isEqualTo(LegalEntityStatus.ACTIVE);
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
        assertThatThrownBy(() -> legalEntity.changeStatus(null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target status is required");
        assertThatThrownBy(() -> legalEntity.rename(" ", "Arabic"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameEn is required");
        assertThatThrownBy(() -> legalEntity.rename("English", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameAr is required");
        assertThatThrownBy(() -> legalEntity.changeCountryCode("SAU"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("countryCode must be a 2-letter ISO code");
        assertThatThrownBy(() -> legalEntity.changeCountryCode("1!"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("countryCode must be a 2-letter ISO code");
    }

    @Test
    void enforcesActiveAndSuspendedStatusLifecycle() {
        LegalEntity legalEntity = new LegalEntity(
                UUID.randomUUID(), "Lifecycle Legal Entity", "Lifecycle Legal Entity AR", null);

        assertThat(LegalEntityStatus.ACTIVE.canTransitionTo(LegalEntityStatus.SUSPENDED)).isTrue();
        assertThat(LegalEntityStatus.SUSPENDED.canTransitionTo(LegalEntityStatus.ACTIVE)).isTrue();
        assertThat(LegalEntityStatus.ACTIVE.canTransitionTo(LegalEntityStatus.ACTIVE)).isFalse();
        assertThat(LegalEntityStatus.SUSPENDED.canTransitionTo(LegalEntityStatus.SUSPENDED)).isFalse();
        assertThat(LegalEntityStatus.ACTIVE.canTransitionTo(null)).isFalse();

        legalEntity.changeStatus(LegalEntityStatus.SUSPENDED, "CR temporarily expired");
        assertThat(legalEntity.getStatus()).isEqualTo(LegalEntityStatus.SUSPENDED);

        legalEntity.changeStatus(LegalEntityStatus.SUSPENDED, "still awaiting renewal");
        assertThat(legalEntity.getStatus()).isEqualTo(LegalEntityStatus.SUSPENDED);

        legalEntity.changeStatus(LegalEntityStatus.ACTIVE, null);
        assertThat(legalEntity.getStatus()).isEqualTo(LegalEntityStatus.ACTIVE);

        legalEntity.changeStatus(LegalEntityStatus.ACTIVE, null);
        assertThat(legalEntity.getStatus()).isEqualTo(LegalEntityStatus.ACTIVE);
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(LegalEntity.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(LegalEntity.class.getAnnotation(Table.class).name()).isEqualTo("legal_entities");

        Constructor<LegalEntity> constructor = LegalEntity.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        // brand_id is optional (nullable) — not mandatory identity (SKB §1.3 / V27)
        assertField("brandId", "brand_id", true);
        assertField("legalNameEn", "legal_name_en", false);
        assertField("legalNameAr", "legal_name_ar", false);
        assertField("commercialRegistrationNumber", "commercial_registration_number", true);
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
