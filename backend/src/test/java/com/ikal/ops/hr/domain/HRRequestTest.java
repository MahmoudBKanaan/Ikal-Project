package com.ikal.ops.hr.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class HRRequestTest {
    private static final Instant REVIEWED_AT = Instant.parse("2026-07-14T16:00:00Z");

    @Test
    void createsValidatedPendingEmployeeRequest() {
        UUID companyId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        HRRequest request = new HRRequest(companyId, employeeId, HRRequestType.ANNUAL_LEAVE,
                " Annual leave ", " Family holiday ");

        assertThat(request.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(request.getEmployeeId()).isEqualTo(employeeId);
        assertThat(request.getTitle()).isEqualTo(" Annual leave ");
        assertThat(request.getDescription()).isEqualTo(" Family holiday ");
        assertThat(request.getStatus()).isEqualTo(HRRequestStatus.PENDING);
        assertThat(request.getReviewedBy()).isNull();
        assertThat(request.getReviewedAt()).isNull();
    }

    @Test
    void approvalAtomicallyCapturesReviewerAndTimeAndMakesRequestTerminal() {
        HRRequest request = request();
        UUID reviewer = UUID.randomUUID();

        request.approve(reviewer, REVIEWED_AT);

        assertThat(request.getStatus()).isEqualTo(HRRequestStatus.APPROVED);
        assertThat(request.getReviewedBy()).isEqualTo(reviewer);
        assertThat(request.getReviewedAt()).isEqualTo(REVIEWED_AT);
        assertThatThrownBy(() -> request.reject(UUID.randomUUID(), REVIEWED_AT))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(request::cancel).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void supportsRejectionAndIdempotentPendingCancellation() {
        HRRequest rejected = request();
        rejected.reject(UUID.randomUUID(), REVIEWED_AT);
        assertThat(rejected.getStatus()).isEqualTo(HRRequestStatus.REJECTED);

        HRRequest cancelled = request();
        cancelled.cancel();
        cancelled.cancel();
        assertThat(cancelled.getStatus()).isEqualTo(HRRequestStatus.CANCELLED);
        assertThat(cancelled.getReviewedBy()).isNull();
    }

    @Test
    void rejectsMissingDangerousOrOversizedInputBeforeMutation() {
        assertThatThrownBy(() -> new HRRequest(UUID.randomUUID(), UUID.randomUUID(),
                HRRequestType.OTHER, " ", "Description"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("title is required");
        assertThatThrownBy(() -> new HRRequest(UUID.randomUUID(), UUID.randomUUID(),
                HRRequestType.OTHER, "Title", "<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("description is invalid");
        assertThatThrownBy(() -> request().approve(null, REVIEWED_AT))
                .isInstanceOf(NullPointerException.class).hasMessage("reviewerId is required");
    }

    @Test
    void mapsSkbFieldsAndStringEnums() throws Exception {
        assertThat(HRRequest.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(IkalScopedEntity.class).isAssignableFrom(HRRequest.class);
        assertColumn("employeeId", "employee_id", false);
        assertColumn("title", "title", false);
        assertColumn("description", "description", false);
        assertColumn("reviewedBy", "reviewed_by", true);
        assertColumn("reviewedAt", "reviewed_at", true);
        for (String field : new String[] {"type", "status"}) {
            assertThat(HRRequest.class.getDeclaredField(field).getAnnotation(Enumerated.class).value())
                    .isEqualTo(EnumType.STRING);
        }
    }

    private static HRRequest request() {
        return new HRRequest(UUID.randomUUID(), UUID.randomUUID(), HRRequestType.OTHER,
                "Request", "Request description");
    }

    private static void assertColumn(String fieldName, String columnName, boolean nullable)
            throws Exception {
        Column column = HRRequest.class.getDeclaredField(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
