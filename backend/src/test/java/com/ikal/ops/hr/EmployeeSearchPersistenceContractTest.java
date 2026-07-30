package com.ikal.ops.hr;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.repository.EmployeeRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class EmployeeSearchPersistenceContractTest {
    @Test
    void migrationAddsNonNullIndexedNormalizedSearchKey() throws Exception {
        String sql = Files.readString(Path.of("src", "main", "resources", "db", "migration",
                "V133__add_employee_normalized_search.sql"));
        assertThat(sql).contains("ADD COLUMN normalized_search_text TEXT")
                .contains("ikal_normalize_arabic_search")
                .contains("ALTER COLUMN normalized_search_text SET NOT NULL")
                .contains("ix_employees_normalized_search_text")
                .contains("deleted_at IS NULL");
    }

    @Test
    void repositorySearchAcceptsOnlyExplicitCompanyAndSupportedFilters() throws Exception {
        assertThat(EmployeeRepository.class.getMethod("searchAccessible", UUID.class, UUID.class,
                UUID.class, EmployeeStatus.class, String.class).getReturnType())
                .isEqualTo(List.class);
    }
}
