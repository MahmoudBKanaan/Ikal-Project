package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.mapper.FileAssetMapper;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class FileDeletionServiceTest {
    private final FileAssetRepository repository = mock(FileAssetRepository.class);
    private final FileAssetMapper mapper = mock(FileAssetMapper.class);
    private final PermissionService permissionService = mock(PermissionService.class);
    private final AuditService auditService = mock(AuditService.class);
    private final FileDeletionService service =
            new FileDeletionService(repository, mapper, permissionService, auditService);

    @Test
    void softDeletesOrdinaryFileWithCompanyPermissionAndAudit() {
        CurrentUser user = user();
        UUID fileId = UUID.randomUUID();
        FileAsset file = file(user.ikalCompanyId(), null, null, FilePurpose.CONTENT_IMAGE);
        FileAssetResponse expected = new FileAssetResponse(
                UUID.randomUUID(), user.ikalCompanyId(), null, null, "image.png", "image/png",
                128, FilePurpose.CONTENT_IMAGE, FileScanStatus.PENDING, FileStatus.DELETED,
                null, file.getUploadedAt());
        when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                .thenReturn(Optional.of(file));
        when(mapper.toResponse(file)).thenReturn(expected);

        assertThat(service.deactivate(fileId, user)).isSameAs(expected);

        assertThat(file.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(file.getDeletedBy()).isEqualTo(user.userId());
        verify(permissionService).require(
                user, "file.manage", RequiredScope.ikalCompany(user.ikalCompanyId()));
        verify(auditService).recordFileDeactivated(
                file.getIkalCompanyId(), null, null, user.userId(), file.getId(),
                FilePurpose.CONTENT_IMAGE.name());
    }

    @Test
    void employeeDocumentUsesStrongScopedUpdatePermission() {
        CurrentUser user = user();
        UUID fileId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        FileAsset file = file(
                user.ikalCompanyId(), legalEntityId, null, FilePurpose.EMPLOYEE_DOCUMENT);
        when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                .thenReturn(Optional.of(file));

        service.deactivate(fileId, user);

        verify(permissionService).require(
                user, "hr.employee.sensitive.update", RequiredScope.legalEntity(legalEntityId));
        verify(permissionService, never()).require(
                user, "file.manage", RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    @Test
    void missingOrCrossTenantFileIsNotEnumeratedOrAudited() {
        CurrentUser user = user();
        UUID fileId = UUID.randomUUID();
        when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deactivate(fileId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(auditService, never()).recordFileDeactivated(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deniedFileManagePermissionPreventsDeletionMappingAndAudit() {
        CurrentUser user = user();
        UUID fileId = UUID.randomUUID();
        FileAsset file = file(user.ikalCompanyId(), null, null, FilePurpose.CONTENT_IMAGE);
        RequiredScope scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                .thenReturn(Optional.of(file));
        doThrow(new AccessDeniedException("denied"))
                .when(permissionService).require(user, "file.manage", scope);

        assertThatThrownBy(() -> service.deactivate(fileId, user))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(file.getStatus()).isNotEqualTo(FileStatus.DELETED);
        verify(mapper, never()).toResponse(org.mockito.ArgumentMatchers.any());
        verify(auditService, never()).recordFileDeactivated(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private static FileAsset file(
            UUID companyId, UUID legalEntityId, UUID brandId, FilePurpose purpose) {
        String filename = purpose == FilePurpose.CONTENT_IMAGE ? "image.png" : "document.pdf";
        String contentType = purpose == FilePurpose.CONTENT_IMAGE ? "image/png" : "application/pdf";
        return new FileAsset(
                companyId, legalEntityId, brandId, filename, filename,
                OpaqueStorageKey.generate(), contentType, 128, purpose, null);
    }

    private static CurrentUser user() {
        UUID companyId = UUID.randomUUID();
        return new CurrentUser(
                UUID.randomUUID(), companyId, "file-manager", Set.of("file.manage"), Set.of());
    }
}
