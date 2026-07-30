package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.integration.PrivateDownloadUrlSigner;
import com.ikal.ops.file.integration.SignedDownloadProperties;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
class CvAccessRestrictionTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    private final PermissionService permissions = mock(PermissionService.class);
    private final AuditService audit = mock(AuditService.class);
    private final CapturingSigner signer = new CapturingSigner();

    @Test
    void genericFileReadDoesNotAuthorizeCvDownload() {
        FileAsset cv = cv(UUID.randomUUID());
        cv.markVirusScanPassed();
        CurrentUser user = user(cv.getIkalCompanyId(), Set.of("file.read"));
        doThrow(new AccessDeniedException("denied"))
                .when(permissions).require(user, "recruitment.application.read",
                        RequiredScope.ikalCompany(cv.getIkalCompanyId()));

        assertThatThrownBy(() -> signedDownloads().createAfterAuthorization(cv, user))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(signer.storageKey).isNull();
        verify(audit, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void crossTenantCvIdentifierUsesNonEnumeratingOutcomeBeforeAuthorizationOrSigning() {
        FileAssetRepository repository = mock(FileAssetRepository.class);
        SignedDownloadService signed = mock(SignedDownloadService.class);
        FileDownloadUrlService service = new FileDownloadUrlService(repository, signed, permissions);
        CurrentUser user = user(UUID.randomUUID(), Set.of("recruitment.application.read"));
        UUID fileId = UUID.randomUUID();
        when(repository.findAccessibleByIdAndIkalCompanyId(fileId, user.ikalCompanyId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(fileId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("file.not_found_or_access_denied");

        verify(signed, never()).createAfterAuthorization(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void pendingInfectedAndFailedCvFilesNeverProduceSignedUrlOrSuccessAudit() {
        FileAsset pending = cv(UUID.randomUUID());
        FileAsset infected = cv(UUID.randomUUID());
        infected.markInfected();
        FileAsset failed = cv(UUID.randomUUID());
        failed.markVirusScanFailed();

        for (FileAsset cv : new FileAsset[] {pending, infected, failed}) {
            assertThatThrownBy(() -> signedDownloads().createAfterAuthorization(
                    cv, user(cv.getIkalCompanyId(), Set.of("recruitment.application.read"))))
                    .isInstanceOf(UploadException.class);
        }

        assertThat(signer.storageKey).isNull();
        verify(audit, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void authorizedCleanCvUsesShortLivedPiiFreeUrlAndRecordsSensitiveAccess() {
        FileAsset cv = cv(UUID.randomUUID());
        cv.markVirusScanPassed();
        CurrentUser user = user(cv.getIkalCompanyId(), Set.of("recruitment.application.read"));

        SignedDownloadUrl result = signedDownloads().createAfterAuthorization(cv, user);

        assertThat(result.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(2)));
        assertThat(result.downloadUrl()).isEqualTo(URI.create("https://storage.example/private"));
        assertThat(SignedDownloadUrl.class.getRecordComponents())
                .extracting(component -> component.getName())
                .containsExactly("downloadUrl", "expiresAt")
                .doesNotContain("storageKey", "originalFilename", "applicantEmail");
        verify(permissions).require(user, "recruitment.application.read",
                RequiredScope.ikalCompany(cv.getIkalCompanyId()));
        verify(audit).recordSensitiveFileDownloaded(cv.getIkalCompanyId(), null, null,
                user.userId(), cv.getId(), "CV");
    }

    private SignedDownloadService signedDownloads() {
        return new SignedDownloadService(signer, new SignedDownloadProperties(null), audit,
                permissions, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static FileAsset cv(UUID companyId) {
        return new FileAsset(companyId, null, null, "candidate.pdf", "candidate.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 1024, FilePurpose.CV, null);
    }

    private static CurrentUser user(UUID companyId, Set<String> permissions) {
        return new CurrentUser(UUID.randomUUID(), companyId, "recruiter", permissions, Set.of());
    }

    private static final class CapturingSigner implements PrivateDownloadUrlSigner {
        private String storageKey;

        @Override
        public URI signPrivateGet(String storageKey, Instant expiresAt) {
            this.storageKey = storageKey;
            return URI.create("https://storage.example/private");
        }
    }
}
