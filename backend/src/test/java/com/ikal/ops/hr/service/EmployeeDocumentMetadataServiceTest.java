package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.hr.domain.DocumentStatus;
import com.ikal.ops.hr.domain.DocumentType;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeDocument;
import com.ikal.ops.hr.dto.CreateEmployeeDocumentRequest;
import com.ikal.ops.hr.dto.EmployeeDocumentResponse;
import com.ikal.ops.hr.repository.EmployeeDocumentRepository;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class EmployeeDocumentMetadataServiceTest {
    @Mock private EmployeeRepository employees;
    @Mock private EmployeeDocumentRepository documents;
    @Mock private FileAssetRepository files;
    @Mock private PermissionService permissions;
    @Mock private AuditService audit;

    @Test
    void registersOnlyCleanEmployeeDocumentFileAndAuditsWithoutFileDetails() throws Exception {
        Employee employee = employee();
        CurrentUser actor = actor(employee.getIkalCompanyId());
        RequiredScope scope = RequiredScope.legalEntity(employee.getLegalEntityId());
        UUID fileId = UUID.randomUUID();
        FileAsset file = org.mockito.Mockito.mock(FileAsset.class);
        when(file.getPurpose()).thenReturn(FilePurpose.EMPLOYEE_DOCUMENT);
        when(file.hasPassedVirusScan()).thenReturn(true);
        when(file.getLegalEntityId()).thenReturn(employee.getLegalEntityId());
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                employee.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(employee));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.update", scope)).thenReturn(true);
        when(files.findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId()))
                .thenReturn(Optional.of(file));
        when(documents.save(any(EmployeeDocument.class))).thenAnswer(invocation -> {
            EmployeeDocument saved = invocation.getArgument(0);
            setId(saved, UUID.randomUUID());
            return saved;
        });

        EmployeeDocumentResponse result = service().create(employee.getId(),
                new CreateEmployeeDocumentRequest(DocumentType.IQAMA, fileId,
                        LocalDate.of(2028, 1, 1)), actor);

        assertThat(result.status()).isEqualTo(DocumentStatus.ACTIVE);
        ArgumentCaptor<AuditCommand> command = ArgumentCaptor.forClass(AuditCommand.class);
        verify(audit).record(command.capture());
        assertThat(command.getValue().detailsJson()).isNull();
        assertThat(command.getValue().toString()).doesNotContain(fileId.toString(), "storage");
    }

    @Test
    void rejectsFileModuleAssetWithWrongPurposeBeforeMetadataPersistence() throws Exception {
        Employee employee = employee();
        CurrentUser actor = actor(employee.getIkalCompanyId());
        RequiredScope scope = RequiredScope.legalEntity(employee.getLegalEntityId());
        UUID fileId = UUID.randomUUID();
        FileAsset file = org.mockito.Mockito.mock(FileAsset.class);
        when(file.getPurpose()).thenReturn(FilePurpose.CV);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                employee.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(employee));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.update", scope)).thenReturn(true);
        when(files.findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId()))
                .thenReturn(Optional.of(file));

        assertThatThrownBy(() -> service().create(employee.getId(),
                new CreateEmployeeDocumentRequest(DocumentType.OTHER, fileId, null), actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(documents, never()).save(any());
        verify(audit, never()).record(any());
    }

    @Test
    void rejectsEmployeeDocumentThatHasNotPassedFileModuleVirusScanning() throws Exception {
        Employee employee = employee();
        CurrentUser actor = actor(employee.getIkalCompanyId());
        RequiredScope scope = RequiredScope.legalEntity(employee.getLegalEntityId());
        UUID fileId = UUID.randomUUID();
        FileAsset file = org.mockito.Mockito.mock(FileAsset.class);
        when(file.getPurpose()).thenReturn(FilePurpose.EMPLOYEE_DOCUMENT);
        when(file.hasPassedVirusScan()).thenReturn(false);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                employee.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(employee));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.update", scope)).thenReturn(true);
        when(files.findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId()))
                .thenReturn(Optional.of(file));

        assertThatThrownBy(() -> service().create(employee.getId(),
                new CreateEmployeeDocumentRequest(DocumentType.OTHER, fileId, null), actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("file.not_found_or_access_denied");

        verify(documents, never()).save(any());
        verify(audit, never()).record(any());
    }

    @Test
    void rejectsCleanEmployeeDocumentOutsideEmployeeScope() throws Exception {
        Employee employee = employee();
        CurrentUser actor = actor(employee.getIkalCompanyId());
        RequiredScope scope = RequiredScope.legalEntity(employee.getLegalEntityId());
        UUID fileId = UUID.randomUUID();
        FileAsset file = org.mockito.Mockito.mock(FileAsset.class);
        when(file.getPurpose()).thenReturn(FilePurpose.EMPLOYEE_DOCUMENT);
        when(file.hasPassedVirusScan()).thenReturn(true);
        when(file.getLegalEntityId()).thenReturn(UUID.randomUUID());
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                employee.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(employee));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.update", scope)).thenReturn(true);
        when(files.findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId()))
                .thenReturn(Optional.of(file));

        assertThatThrownBy(() -> service().create(employee.getId(),
                new CreateEmployeeDocumentRequest(DocumentType.OTHER, fileId, null), actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("file.not_found_or_access_denied");

        verify(documents, never()).save(any());
        verify(audit, never()).record(any());
    }

    @Test
    void listsMetadataWithoutStorageCredentialsAndAuditsSensitiveRead() throws Exception {
        Employee employee = employee();
        CurrentUser actor = actor(employee.getIkalCompanyId());
        RequiredScope scope = RequiredScope.legalEntity(employee.getLegalEntityId());
        EmployeeDocument document = new EmployeeDocument(employee.getIkalCompanyId(),
                employee.getId(), DocumentType.PASSPORT, UUID.randomUUID(), null);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                employee.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(employee));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.read", scope)).thenReturn(true);
        when(documents.findAllByEmployeeIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                employee.getId(), actor.ikalCompanyId())).thenReturn(List.of(document));

        assertThat(service().list(employee.getId(), actor)).hasSize(1);
        assertThat(EmployeeDocumentResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("storageKey", "downloadUrl", "content", "ikalCompanyId");
        verify(audit).recordEmployeeSensitiveDataRead(actor.ikalCompanyId(), actor.userId(),
                employee.getId(), scope);
    }

    private EmployeeDocumentMetadataService service() {
        return new EmployeeDocumentMetadataService(employees, documents, files, permissions, audit);
    }

    private static Employee employee() throws Exception {
        Employee employee = new Employee(UUID.randomUUID(), UUID.randomUUID(), null, "EMP-1",
                "Employee", "موظف", "+966501234567", null, LocalDate.of(2024, 1, 1));
        setId(employee, UUID.randomUUID());
        return employee;
    }

    private static CurrentUser actor(UUID companyId) {
        return new CurrentUser(UUID.randomUUID(), companyId, "hr-manager",
                Set.of("hr.employee.sensitive.read", "hr.employee.sensitive.update"), Set.of());
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
