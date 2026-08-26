package com.ikal.ops.hr;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator;
import com.ikal.ops.hr.repository.EmployeeRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Collection;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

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
    void repositorySearchAcceptsExplicitFiltersExactScopeSetsAndPagination() throws Exception {
        assertThat(EmployeeRepository.class.getMethod("searchAccessible", UUID.class, UUID.class,
                UUID.class, UUID.class, UUID.class, EmployeeStatus.class,
                EmployeeDocumentExpiryIndicator.class, String.class, LocalDate.class,
                LocalDate.class, boolean.class, Collection.class, Collection.class,
                Collection.class, Collection.class, Pageable.class).getReturnType())
                .isEqualTo(Page.class);
    }
}
