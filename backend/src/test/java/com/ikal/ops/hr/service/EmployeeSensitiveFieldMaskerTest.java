package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.domain.HRRequestType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class EmployeeSensitiveFieldMaskerTest {
    @Test
    void masksWesternAndArabicDigitPhonesWhileKeepingOnlyLastFourDigits() {
        assertThat(EmployeeSensitiveFieldMasker.maskPhone("+966 50 123 4567"))
                .isEqualTo("+*** ** *** 4567");
        assertThat(EmployeeSensitiveFieldMasker.maskPhone("+٩٦٦٥٠١٢٣٤٥٦٧"))
                .isEqualTo("+********٤٥٦٧");
        assertThat(EmployeeSensitiveFieldMasker.maskPhone("1234")).isEqualTo("****");
        assertThat(EmployeeSensitiveFieldMasker.maskPhone(null)).isNull();
    }

    @Test
    void masksEmailLocalPartAndFailsClosedForMalformedValues() {
        assertThat(EmployeeSensitiveFieldMasker.maskEmail("employee@example.com"))
                .isEqualTo("e***@example.com");
        assertThat(EmployeeSensitiveFieldMasker.maskEmail("a@example.com"))
                .isEqualTo("***@example.com");
        assertThat(EmployeeSensitiveFieldMasker.maskEmail("not-an-email"))
                .isEqualTo("[REDACTED]");
        assertThat(EmployeeSensitiveFieldMasker.maskEmail(" ")).isNull();
    }

    @Test
    void employeeResponseCreatesMaskedProjectionWithoutMutatingRawAuthorizedResponse() {
        EmployeeResponse authorized = new EmployeeResponse(UUID.randomUUID(), null, null,
                "EMP-1", "Ahmed Ali", "أحمد علي", "+966501234567", "ahmed@example.com",
                LocalDate.of(2024, 1, 1), EmployeeStatus.ACTIVE);

        EmployeeResponse masked = authorized.maskedSensitiveFields();

        assertThat(masked.phone()).isEqualTo("+********4567");
        assertThat(masked.email()).isEqualTo("a***@example.com");
        assertThat(authorized.phone()).isEqualTo("+966501234567");
    }

    @Test
    void dtoStringRepresentationsNeverContainEmployeeOrRequestTextPii() {
        EmployeeResponse employee = new EmployeeResponse(UUID.randomUUID(), null, null,
                "EMP-1", "Sensitive Name", "اسم حساس", "+966501234567",
                "private@example.com", LocalDate.of(2024, 1, 1), EmployeeStatus.ACTIVE);
        HRRequestResponse request = new HRRequestResponse(UUID.randomUUID(), UUID.randomUUID(),
                HRRequestType.OTHER, "Private title", "Private medical details",
                HRRequestStatus.PENDING, null, Instant.now(), null);

        assertThat(employee.toString()).contains("[REDACTED]")
                .doesNotContain("Sensitive Name", "اسم حساس", "+966501234567",
                        "private@example.com");
        assertThat(request.toString()).contains("title=[REDACTED]", "description=[REDACTED]")
                .doesNotContain("Private title", "Private medical details");
    }
}
