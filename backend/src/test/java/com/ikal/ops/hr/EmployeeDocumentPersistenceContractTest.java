package com.ikal.ops.hr;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.repository.EmployeeDocumentRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class EmployeeDocumentPersistenceContractTest {
    @Test
    void migrationLinksEmployeeToPrivateFileWithConstrainedMetadata() throws Exception {
        String sql = Files.readString(Path.of("src", "main", "resources", "db", "migration",
                "V131__create_employee_documents.sql"));
        assertThat(sql).contains("CREATE TABLE employee_documents")
                .contains("employee_id UUID NOT NULL REFERENCES employees(id)")
                .contains("file_id UUID NOT NULL REFERENCES file_assets(id)")
                .contains("ck_employee_documents_type")
                .contains("ck_employee_documents_status")
                .contains("uq_employee_documents_active_file")
                .doesNotContain("document_content", "document_bytes", "storage_key",
                        "file_url", "file_path", "original_filename");
    }

    @Test
    void repositoryQueriesAreTenantAndSoftDeleteScoped() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(EmployeeDocumentRepository.class);
        assertThat(EmployeeDocumentRepository.class.getMethod(
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", UUID.class, UUID.class)
                .getReturnType()).isEqualTo(Optional.class);
        assertThat(EmployeeDocumentRepository.class.getMethod(
                "findAllByEmployeeIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc",
                UUID.class, UUID.class).getReturnType()).isEqualTo(List.class);
    }
}
