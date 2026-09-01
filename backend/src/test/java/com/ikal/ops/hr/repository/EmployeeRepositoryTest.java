package com.ikal.ops.hr.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeAssignment;
import com.ikal.ops.hr.domain.EmployeeDocument;
import com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator;
import com.ikal.ops.support.BaseIntegrationTest;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest(properties = "spring.flyway.target=253")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackageClasses = {Employee.class, EmployeeAssignment.class, EmployeeDocument.class})
@EnableJpaRepositories(basePackageClasses = EmployeeRepository.class)
@ContextConfiguration(classes = EmployeeRepositoryTest.TestApplication.class)
class EmployeeRepositoryTest extends BaseIntegrationTest {

    @Autowired private EmployeeRepository employees;

    @Test
    void defaultManagementSearchRunsWithOptionalFiltersUnset() {
        UUID companyId = UUID.randomUUID();
        UUID emptyScope = new UUID(0L, 0L);

        var page = employees.searchAccessible(
                companyId,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                LocalDate.of(2026, 8, 27),
                LocalDate.of(2026, 9, 26),
                true,
                Set.of(emptyScope),
                Set.of(emptyScope),
                Set.of(emptyScope),
                Set.of(emptyScope),
                PageRequest.of(0, 20, Sort.by("employeeNumber", "id")));

        assertThat(page).isEmpty();

        for (EmployeeDocumentExpiryIndicator indicator : EmployeeDocumentExpiryIndicator.values()) {
            assertThat(employees.searchAccessible(
                            companyId,
                            null,
                            null,
                            null,
                            null,
                            null,
                            indicator,
                            null,
                            LocalDate.of(2026, 8, 27),
                            LocalDate.of(2026, 9, 26),
                            true,
                            Set.of(emptyScope),
                            Set.of(emptyScope),
                            Set.of(emptyScope),
                            Set.of(emptyScope),
                            PageRequest.of(0, 20, Sort.by("employeeNumber", "id"))))
                    .isEmpty();
        }
    }

    @SpringBootConfiguration
    static class TestApplication {}
}
