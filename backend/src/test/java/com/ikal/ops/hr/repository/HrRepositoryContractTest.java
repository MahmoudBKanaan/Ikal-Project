package com.ikal.ops.hr.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class HrRepositoryContractTest {
    @Test
    void employeeQueriesAreTenantAndSoftDeleteScoped() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(EmployeeRepository.class);
        assertReturnType(EmployeeRepository.class,
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", Optional.class,
                UUID.class, UUID.class);
        assertReturnType(EmployeeRepository.class,
                "findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEmployeeNumberAsc", List.class,
                UUID.class);
        assertReturnType(EmployeeRepository.class, "searchAccessible", Page.class,
                UUID.class, UUID.class, UUID.class, UUID.class, UUID.class,
                EmployeeStatus.class, EmployeeDocumentExpiryIndicator.class, String.class,
                LocalDate.class, LocalDate.class, boolean.class, Collection.class,
                Collection.class, Collection.class, Collection.class, Pageable.class);
    }

    @Test
    void employeeDocumentQueriesRequireCompanyScopeAndExcludeDeletedMetadata() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(EmployeeDocumentRepository.class);
        assertReturnType(EmployeeDocumentRepository.class,
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", Optional.class,
                UUID.class, UUID.class);
        assertReturnType(EmployeeDocumentRepository.class,
                "findAllByEmployeeIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc",
                List.class, UUID.class, UUID.class);
        assertReturnType(EmployeeDocumentRepository.class,
                "existsByFileIdAndIkalCompanyIdAndDeletedAtIsNull", boolean.class,
                UUID.class, UUID.class);
    }

    @Test
    void hrRequestQueriesAreTenantAndSoftDeleteScoped() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(HRRequestRepository.class);
        assertReturnType(HRRequestRepository.class,
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", Optional.class,
                UUID.class, UUID.class);
        assertReturnType(HRRequestRepository.class,
                "findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",
                List.class, UUID.class, HRRequestStatus.class);
        assertReturnType(HRRequestRepository.class, "searchAccessible", List.class,
                UUID.class, UUID.class, HRRequestStatus.class);
    }

    private static void assertReturnType(Class<?> repository, String method,
            Class<?> returnType, Class<?>... parameters) throws Exception {
        assertThat(repository.getMethod(method, parameters).getReturnType()).isEqualTo(returnType);
    }
}
