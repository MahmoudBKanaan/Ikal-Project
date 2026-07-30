package com.ikal.ops.hr;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.repository.EmployeeRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class EmployeePersistenceContractTest {
    @Test
    void migrationCreatesScopedConstrainedEmployeeTable() throws Exception {
        String sql = Files.readString(Path.of("src", "main", "resources", "db", "migration",
                "V130__create_employees.sql"));
        assertThat(sql).contains("CREATE TABLE employees")
                .contains("ikal_company_id UUID NOT NULL")
                .contains("legal_entity_id UUID")
                .contains("brand_id UUID")
                .contains("full_name_en VARCHAR(255) NOT NULL")
                .contains("full_name_ar VARCHAR(255) NOT NULL")
                .contains("uq_employees_company_number_active")
                .contains("lower(employee_number)")
                .contains("deleted_at IS NULL");
    }

    @Test
    void repositoryOnlyExposesTenantAndSoftDeleteSafeBusinessQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(EmployeeRepository.class);
        assertThat(EmployeeRepository.class.getMethod(
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", UUID.class, UUID.class)
                .getReturnType()).isEqualTo(Optional.class);
        assertThat(EmployeeRepository.class.getMethod(
                "findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEmployeeNumberAsc", UUID.class)
                .getReturnType()).isEqualTo(List.class);
    }
}
