package com.ikal.ops.hr.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class EmployeePhoneTest {
    @Test
    void storesTrimmedSaudiAndArabicDigitPhoneFormats() {
        assertThat(employee(" +966 50 123 4567 ").getPhone()).isEqualTo("+966 50 123 4567");
        assertThat(employee("+٩٦٦ ٥٠ ١٢٣ ٤٥٦٧").getPhone()).isEqualTo("+٩٦٦ ٥٠ ١٢٣ ٤٥٦٧");
    }

    @Test
    void rejectsBlankMalformedDangerousAndImplausiblePhoneValues() {
        assertInvalid(null, "phone is required");
        assertInvalid(" ", "phone is required");
        assertInvalid("123", "phone is invalid");
        assertInvalid("+966ABC123456", "phone is invalid");
        assertInvalid("96+6501234567", "phone is invalid");
        assertInvalid("++966501234567", "phone is invalid");
        assertInvalid("<script>alert(1)</script>", "phone is invalid");
    }

    @Test
    void phoneColumnIsRequiredAndBounded() throws Exception {
        Column column = Employee.class.getDeclaredField("phone").getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo("phone");
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(50);
    }

    private static Employee employee(String phone) {
        return new Employee(UUID.randomUUID(), null, null, "EMP-1", "Employee", "موظف",
                phone, null, LocalDate.of(2026, 7, 14));
    }

    private static void assertInvalid(String phone, String message) {
        assertThatThrownBy(() -> employee(phone))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }
}
