package com.ikal.ops.hr.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class EmployeeTest {
    @Test
    void createsCompanyScopedBilingualEmployeeWithOptionalOwnershipAndEmail() {
        UUID companyId = UUID.randomUUID();
        Employee employee = new Employee(companyId, null, null, " EMP-001 ",
                " Ahmed Ali ", " أحمد علي ", "+966500000000", " AHMED@EXAMPLE.COM ",
                LocalDate.of(2026, 7, 14));

        assertThat(employee.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(employee.getLegalEntityId()).isNull();
        assertThat(employee.getBrandId()).isNull();
        assertThat(employee.getEmployeeNumber()).isEqualTo("EMP-001");
        assertThat(employee.getFullNameEn()).isEqualTo("Ahmed Ali");
        assertThat(employee.getFullNameAr()).isEqualTo("أحمد علي");
        assertThat(employee.getEmail()).isEqualTo("ahmed@example.com");
        assertThat(employee.getHireDate()).isEqualTo(LocalDate.of(2026, 7, 14));
        assertThat(employee.getStatus()).isEqualTo(EmployeeStatus.ACTIVE);
    }

    @Test
    void keepsArabicDisplayNameAndSearchKeySeparateAcrossUpdates() {
        Employee employee = employee("EMP-1", "Ibrahim", "إِبــراهيم السُّلَيمان",
                "+966500000000", null);

        assertThat(employee.getFullNameAr()).isEqualTo("إِبــراهيم السُّلَيمان");
        assertThat(employee.getNormalizedSearchText())
                .contains("ابراهيم السليمان", "ibrahim", "emp-1");

        employee.update(null, null, "Ahmed", "أَحــمد العُتَيبي",
                "+966500000000", null, LocalDate.of(2026, 7, 14));

        assertThat(employee.getFullNameAr()).isEqualTo("أَحــمد العُتَيبي");
        assertThat(employee.getNormalizedSearchText())
                .contains("احمد العتيبي", "ahmed")
                .doesNotContain("ابراهيم");
    }

    @Test
    void validatesRequiredSensitiveFieldsAndDangerousContent() {
        assertThatThrownBy(() -> employee(" ", "Ahmed", "أحمد", "+966500000000", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("employeeNumber is required");
        assertThatThrownBy(() -> employee("EMP-1", "<script>alert(1)</script>", "أحمد",
                "+966500000000", null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> employee("EMP-1", "Ahmed", "أحمد", "+966500000000", "bad"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("email is invalid");
        assertThatThrownBy(() -> new Employee(UUID.randomUUID(), null, null, "EMP-1",
                "Ahmed", "أحمد", "+966500000000", null, null))
                .isInstanceOf(NullPointerException.class).hasMessage("hireDate is required");
    }

    @Test
    void mapsSkbFieldsAndKeepsPiiOutOfGenericSerialization() throws Exception {
        assertThat(Employee.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(IkalScopedEntity.class).isAssignableFrom(Employee.class);
        assertColumn("legalEntityId", "legal_entity_id", true);
        assertColumn("brandId", "brand_id", true);
        assertColumn("employeeNumber", "employee_number", false);
        assertColumn("fullNameEn", "full_name_en", false);
        assertColumn("fullNameAr", "full_name_ar", false);
        assertColumn("phone", "phone", false);
        assertColumn("email", "email", true);
        assertColumn("hireDate", "hire_date", false);
        Field status = Employee.class.getDeclaredField("status");
        assertThat(status.getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(Employee.class.getMethod("getPhone").getAnnotation(JsonIgnore.class)).isNotNull();
        assertThat(Employee.class.getMethod("getEmail").getAnnotation(JsonIgnore.class)).isNotNull();
    }

    private static Employee employee(String number, String nameEn, String nameAr,
            String phone, String email) {
        return new Employee(UUID.randomUUID(), null, null, number, nameEn, nameAr, phone,
                email, LocalDate.of(2026, 7, 14));
    }

    private static void assertColumn(String fieldName, String columnName, boolean nullable)
            throws Exception {
        Column column = Employee.class.getDeclaredField(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
