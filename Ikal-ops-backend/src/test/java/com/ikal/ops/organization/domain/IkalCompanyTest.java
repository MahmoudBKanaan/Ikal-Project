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
import org.junit.jupiter.api.Test;

class IkalCompanyTest {

    @Test
    void createsActiveCompanyWithKnowledgeBaseDefaults() {
        IkalCompany company = new IkalCompany(" Ikal Group ", " مجموعة إدراك ", " EDR ");

        assertThat(company.getNameEn()).isEqualTo("Ikal Group");
        assertThat(company.getNameAr()).isEqualTo("مجموعة إدراك");
        assertThat(company.getCode()).isEqualTo("EDR");
        assertThat(company.getCountryCode()).isEqualTo("SA");
        assertThat(company.getTimezone()).isEqualTo("Asia/Riyadh");
        assertThat(company.getDefaultCurrency()).isEqualTo("SAR");
        assertThat(company.getStatus()).isEqualTo(CompanyStatus.ACTIVE);
    }

    @Test
    void requiresCoreCompanyFields() {
        assertThatThrownBy(() -> new IkalCompany(" ", "Arabic", "EDR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new IkalCompany("English", " ", "EDR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new IkalCompany("English", "Arabic", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("code is required");
    }

    @Test
    void supportsKnowledgeBaseLifecycleMethods() {
        IkalCompany company = new IkalCompany("Ikal Group", "Ikal Group AR", "EDR");

        company.suspend("maintenance");
        company.rename("Ikal Holding", "Ikal Holding AR");
        company.changeDefaultCurrency(" usd ");
        company.changeTimezone(" Asia/Dubai ");

        assertThat(company.getStatus()).isEqualTo(CompanyStatus.SUSPENDED);
        assertThat(company.getNameEn()).isEqualTo("Ikal Holding");
        assertThat(company.getNameAr()).isEqualTo("Ikal Holding AR");
        assertThat(company.getDefaultCurrency()).isEqualTo("USD");
        assertThat(company.getTimezone()).isEqualTo("Asia/Dubai");

        company.activate();

        assertThat(company.getStatus()).isEqualTo(CompanyStatus.ACTIVE);
    }

    @Test
    void validatesLifecycleInputs() {
        IkalCompany company = new IkalCompany("Ikal Group", "Ikal Group AR", "EDR");

        assertThatThrownBy(() -> company.suspend(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        assertThatThrownBy(() -> company.rename(" ", "Arabic"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> company.rename("English", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> company.changeDefaultCurrency("US"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("currency must be a 3-letter ISO code");
        assertThatThrownBy(() -> company.changeTimezone(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("timezone is required");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(IkalCompany.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(IkalCompany.class.getAnnotation(Table.class).name()).isEqualTo("ikal_companies");

        Constructor<IkalCompany> constructor = IkalCompany.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("code", "code", false);
        assertField("countryCode", "country_code", false);
        assertField("timezone", "timezone", false);
        assertField("defaultCurrency", "default_currency", false);
        assertField("status", "status", false);

        Enumerated enumerated = field("status").getAnnotation(Enumerated.class);
        assertThat(enumerated).isNotNull();
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return IkalCompany.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
