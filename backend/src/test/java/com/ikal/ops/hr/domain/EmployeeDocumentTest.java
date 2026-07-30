package com.ikal.ops.hr.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class EmployeeDocumentTest {
    @Test
    void createsCompanyScopedMetadataLinkWithoutDocumentContents() {
        UUID companyId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        LocalDate expiry = LocalDate.of(2028, 7, 14);

        EmployeeDocument document = new EmployeeDocument(companyId, employeeId,
                DocumentType.IQAMA, fileId, expiry);

        assertThat(document.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(document.getEmployeeId()).isEqualTo(employeeId);
        assertThat(document.getType()).isEqualTo(DocumentType.IQAMA);
        assertThat(document.getFileId()).isEqualTo(fileId);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.ACTIVE);
        assertThat(document.getExpiresAt()).isEqualTo(expiry);
        assertThat(EmployeeDocument.class.getDeclaredFields())
                .extracting(java.lang.reflect.Field::getName)
                .doesNotContain("content", "bytes", "storageKey", "downloadUrl");
    }

    @Test
    void validatesRequiredReferencesAndSupportsControlledLifecycle() {
        assertThatThrownBy(() -> new EmployeeDocument(UUID.randomUUID(), null,
                DocumentType.OTHER, UUID.randomUUID(), null))
                .isInstanceOf(NullPointerException.class).hasMessage("employeeId is required");
        EmployeeDocument document = document();
        document.markExpired();
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.EXPIRED);
        assertThatThrownBy(document::markExpired).isInstanceOf(IllegalStateException.class);
        document.revoke();
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.REVOKED);
        document.revoke();
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.REVOKED);
    }

    @Test
    void mapsSkbFieldsUsingStringEnums() throws Exception {
        assertThat(EmployeeDocument.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(IkalScopedEntity.class).isAssignableFrom(EmployeeDocument.class);
        assertColumn("employeeId", "employee_id", false);
        assertColumn("fileId", "file_id", false);
        assertColumn("expiresAt", "expires_at", true);
        for (String field : new String[] {"type", "status"}) {
            assertThat(EmployeeDocument.class.getDeclaredField(field)
                    .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        }
    }

    private static EmployeeDocument document() {
        return new EmployeeDocument(UUID.randomUUID(), UUID.randomUUID(),
                DocumentType.EMPLOYMENT_CONTRACT, UUID.randomUUID(), null);
    }

    private static void assertColumn(String fieldName, String columnName, boolean nullable)
            throws Exception {
        Column column = EmployeeDocument.class.getDeclaredField(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
