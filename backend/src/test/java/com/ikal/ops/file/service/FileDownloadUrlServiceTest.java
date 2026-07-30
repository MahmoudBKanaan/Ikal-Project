package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class FileDownloadUrlServiceTest {
    private final FileAssetRepository repository = mock(FileAssetRepository.class);
    private final SignedDownloadService signedDownloadService = mock(SignedDownloadService.class);
    private final PermissionService permissionService = mock(PermissionService.class);
    private final FileDownloadUrlService service = new FileDownloadUrlService(
            repository, signedDownloadService, permissionService);

    @Test
    void loadsWithinAuthenticatedCompanyAndSignsCleanNonSensitiveFile() {
        CurrentUser user = user();
        UUID fileId = UUID.randomUUID();
        FileAsset file = cleanFile(user.ikalCompanyId(), FilePurpose.CONTENT_IMAGE);
        SignedDownloadUrl expected = new SignedDownloadUrl(
                URI.create("https://storage.example/signed-get"),
                Instant.parse("2026-07-14T10:02:00Z"));
        when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                .thenReturn(Optional.of(file));
        when(signedDownloadService.createAfterAuthorization(file, user)).thenReturn(expected);

        SignedDownloadUrl result = service.create(fileId, user);

        assertThat(result).isSameAs(expected);
        verify(permissionService).require(
                user, "file.read", RequiredScope.ikalCompany(user.ikalCompanyId()));
        verify(signedDownloadService).createAfterAuthorization(file, user);
    }

    @Test
    void missingOrCrossTenantFileUsesNonEnumeratingFailure() {
        CurrentUser user = user();
        UUID fileId = UUID.randomUUID();
        when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(fileId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(signedDownloadService, never()).createAfterAuthorization(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void everySensitivePurposeDelegatesToItsStrongPolicyWithoutGenericFileRead() {
        CurrentUser user = user();
        for (FilePurpose purpose : Set.of(
                FilePurpose.CV,
                FilePurpose.EMPLOYEE_DOCUMENT,
                FilePurpose.LEGAL_ENTITY_CERTIFICATE)) {
            UUID fileId = UUID.randomUUID();
            FileAsset sensitiveFile = cleanFile(user.ikalCompanyId(), purpose);
            when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                    .thenReturn(Optional.of(sensitiveFile));

            service.create(fileId, user);

            verify(signedDownloadService).createAfterAuthorization(sensitiveFile, user);
        }
        verify(permissionService, never()).require(
                user, "file.read", RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    @Test
    void deniedFileReadPermissionPreventsOrdinaryDownloadSigning() {
        CurrentUser user = user();
        UUID fileId = UUID.randomUUID();
        FileAsset file = cleanFile(user.ikalCompanyId(), FilePurpose.CONTENT_IMAGE);
        RequiredScope scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                .thenReturn(Optional.of(file));
        doThrow(new AccessDeniedException("denied"))
                .when(permissionService).require(user, "file.read", scope);

        assertThatThrownBy(() -> service.create(fileId, user))
                .isInstanceOf(AccessDeniedException.class);

        verify(signedDownloadService, never()).createAfterAuthorization(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private static FileAsset cleanFile(UUID companyId, FilePurpose purpose) {
        FileAsset file = new FileAsset(
                companyId, null, null, "file.png", "file.png",
                OpaqueStorageKey.generate(), "image/png", 128, purpose, null);
        file.markVirusScanPassed();
        return file;
    }

    private static CurrentUser user() {
        UUID companyId = UUID.randomUUID();
        return new CurrentUser(
                UUID.randomUUID(), companyId, "file-reader", Set.of("file.read"), Set.of());
    }
}
