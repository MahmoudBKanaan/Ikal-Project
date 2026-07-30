package com.ikal.ops.hr;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.repository.HRRequestRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class HRRequestPersistenceContractTest {
    @Test
    void migrationEnforcesEmployeeReviewAndLifecycleInvariants() throws Exception {
        String sql = Files.readString(Path.of("src", "main", "resources", "db", "migration",
                "V132__create_hr_requests.sql"));
        assertThat(sql).contains("CREATE TABLE hr_requests")
                .contains("employee_id UUID NOT NULL REFERENCES employees(id)")
                .contains("reviewed_by UUID REFERENCES app_users(id)")
                .contains("ck_hr_requests_review")
                .contains("ck_hr_requests_status")
                .contains("deleted_at IS NULL");
    }

    @Test
    void repositoryQueriesAreTenantAndSoftDeleteScoped() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(HRRequestRepository.class);
        assertThat(HRRequestRepository.class.getMethod(
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", UUID.class, UUID.class)
                .getReturnType()).isEqualTo(Optional.class);
        assertThat(HRRequestRepository.class.getMethod(
                "findAllByEmployeeIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc",
                UUID.class, UUID.class).getReturnType()).isEqualTo(List.class);
        assertThat(HRRequestRepository.class.getMethod(
                "findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",
                UUID.class, HRRequestStatus.class).getReturnType()).isEqualTo(List.class);
    }
}
