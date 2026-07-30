package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.integration.PrivateDownloadUrlSigner;
import com.ikal.ops.file.integration.SignedDownloadProperties;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class SignedDownloadServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T10:00:00Z");
    private final AuditService auditService = mock(AuditService.class);
    private final PermissionService permissionService = mock(PermissionService.class);

    @Test
    void generatesPrivateSignedGetAndAuditsSensitiveAccess() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = new SignedDownloadService(
                signer,
                new SignedDownloadProperties(null),
                auditService,
                permissionService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        FileAsset fileAsset = cleanFileAsset();
        CurrentUser actor = user(fileAsset.getIkalCompanyId(), Set.of());

        SignedDownloadUrl result = service.createAfterAuthorization(fileAsset, actor);

        assertThat(signer.storageKey).isEqualTo(fileAsset.getStorageKey());
        assertThat(signer.expiresAt).isEqualTo(NOW.plus(Duration.ofMinutes(2)));
        assertThat(result.downloadUrl()).isEqualTo(URI.create("https://storage.example/signed-get"));
        assertThat(result.expiresAt()).isEqualTo(signer.expiresAt);
        assertThat(SignedDownloadUrl.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("storageKey");
        verify(auditService).recordSensitiveFileDownloaded(
                fileAsset.getIkalCompanyId(), fileAsset.getLegalEntityId(), fileAsset.getBrandId(),
                actor.userId(), fileAsset.getId(), FilePurpose.EMPLOYEE_DOCUMENT.name());
    }

    @Test
    void blocksFailedScanBeforeCallingSigner() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = new SignedDownloadService(
                signer,
                new SignedDownloadProperties(Duration.ofMinutes(1)),
                auditService,
                permissionService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        FileAsset failed = newFileAsset();
        failed.markVirusScanFailed();

        assertThatThrownBy(() -> service.createAfterAuthorization(
                        failed, user(failed.getIkalCompanyId(), Set.of())))
                .isInstanceOfSatisfying(
                        com.ikal.ops.common.exception.UploadException.class,
                        exception -> assertThat(exception.reason()).contains(
                                com.ikal.ops.common.exception.UploadException.UploadFailureReason
                                        .SCAN_FAILED));
        assertThat(signer.storageKey).isNull();
        verify(auditService, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsDownloadTtlLongerThanFiveMinutes() {
        assertThatThrownBy(() -> new SignedDownloadProperties(Duration.ofMinutes(6)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("signedDownloadTtl must be between PT0S and PT5M");
    }

    @Test
    void doesNotCreateSensitiveAuditForPublicContentImage() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = new SignedDownloadService(
                signer,
                new SignedDownloadProperties(null),
                auditService,
                permissionService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        FileAsset publicImage = new FileAsset(
                java.util.UUID.randomUUID(), null, null, "content.png", "content.png",
                OpaqueStorageKey.generate(), "image/png", 128,
                FilePurpose.CONTENT_IMAGE, null);
        publicImage.markVirusScanPassed();

        service.createAfterAuthorization(
                publicImage, user(publicImage.getIkalCompanyId(), Set.of()));

        verify(auditService, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void requiresCompanyScopedRecruitmentApplicationReadForCv() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        FileAsset cv = cleanFileAsset(FilePurpose.CV);
        CurrentUser recruiter = user(
                cv.getIkalCompanyId(), Set.of("recruitment.application.read"));

        service.createAfterAuthorization(cv, recruiter);

        verify(permissionService).require(
                recruiter,
                "recruitment.application.read",
                RequiredScope.ikalCompany(cv.getIkalCompanyId()));
        assertThat(signer.storageKey).isEqualTo(cv.getStorageKey());
    }

    @Test
    void auditsSuccessfulCvDownloadWithActorAndFileScopeIdentifiers() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        FileAsset cv = cleanFileAsset(FilePurpose.CV);
        CurrentUser recruiter = user(
                cv.getIkalCompanyId(), Set.of("recruitment.application.read"));

        service.createAfterAuthorization(cv, recruiter);

        verify(auditService).recordSensitiveFileDownloaded(
                cv.getIkalCompanyId(), cv.getLegalEntityId(), cv.getBrandId(),
                recruiter.userId(), cv.getId(), FilePurpose.CV.name());
    }

    @Test
    void deniedCvPermissionPreventsSigningAndSuccessAudit() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        FileAsset cv = cleanFileAsset(FilePurpose.CV);
        CurrentUser user = user(cv.getIkalCompanyId(), Set.of());
        RequiredScope companyScope = RequiredScope.ikalCompany(cv.getIkalCompanyId());
        doThrow(new AccessDeniedException("denied"))
                .when(permissionService)
                .require(user, "recruitment.application.read", companyScope);

        assertThatThrownBy(() -> service.createAfterAuthorization(cv, user))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(signer.storageKey).isNull();
        verify(auditService, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void requiresLegalEntityScopedHrSensitiveReadForEmployeeDocument() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        FileAsset document = cleanFileAsset(FilePurpose.EMPLOYEE_DOCUMENT);
        CurrentUser hrUser = user(
                document.getIkalCompanyId(), Set.of("hr.employee.sensitive.read"));

        service.createAfterAuthorization(document, hrUser);

        verify(permissionService).require(
                hrUser,
                "hr.employee.sensitive.read",
                RequiredScope.legalEntity(document.getLegalEntityId()));
        assertThat(signer.storageKey).isEqualTo(document.getStorageKey());
    }

    @Test
    void deniedEmployeeDocumentPermissionPreventsSigningAndSuccessAudit() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        FileAsset document = cleanFileAsset(FilePurpose.EMPLOYEE_DOCUMENT);
        CurrentUser user = user(document.getIkalCompanyId(), Set.of());
        RequiredScope legalEntityScope = RequiredScope.legalEntity(document.getLegalEntityId());
        doThrow(new AccessDeniedException("denied"))
                .when(permissionService)
                .require(user, "hr.employee.sensitive.read", legalEntityScope);

        assertThatThrownBy(() -> service.createAfterAuthorization(document, user))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(signer.storageKey).isNull();
        verify(auditService, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void usesBrandScopeWhenEmployeeDocumentHasNoLegalEntity() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        FileAsset document = new FileAsset(
                companyId, null, brandId, "document.pdf", "document.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 128,
                FilePurpose.EMPLOYEE_DOCUMENT, null);
        document.markVirusScanPassed();
        CurrentUser hrUser = user(companyId, Set.of("hr.employee.sensitive.read"));

        service.createAfterAuthorization(document, hrUser);

        verify(permissionService).require(
                hrUser, "hr.employee.sensitive.read", RequiredScope.brand(brandId));
    }

    @Test
    void employeeDocumentWithoutLegalEntityOrBrandScopeIsDeniedBeforeSigningOrAudit() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        UUID companyId = UUID.randomUUID();
        FileAsset document = new FileAsset(
                companyId, null, null, "document.pdf", "document.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 128,
                FilePurpose.EMPLOYEE_DOCUMENT, null);
        document.markVirusScanPassed();

        assertThatThrownBy(() -> service.createAfterAuthorization(
                        document,
                        user(companyId, Set.of("hr.employee.sensitive.read"))))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Employee document has no authorized scope");

        assertThat(signer.storageKey).isNull();
        verify(auditService, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void requiresLegalEntityScopedCertificateReadPermission() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        FileAsset certificate = cleanFileAsset(FilePurpose.LEGAL_ENTITY_CERTIFICATE);
        CurrentUser legalUser = user(
                certificate.getIkalCompanyId(), Set.of("legal_entity.certificate.read"));

        service.createAfterAuthorization(certificate, legalUser);

        verify(permissionService).require(
                legalUser,
                "legal_entity.certificate.read",
                RequiredScope.legalEntity(certificate.getLegalEntityId()));
        assertThat(signer.storageKey).isEqualTo(certificate.getStorageKey());
    }

    @Test
    void auditsSuccessfulLegalEntityCertificateDownloadWithLegalEntityScope() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        FileAsset certificate = cleanFileAsset(FilePurpose.LEGAL_ENTITY_CERTIFICATE);
        CurrentUser legalUser = user(
                certificate.getIkalCompanyId(), Set.of("legal_entity.certificate.read"));

        service.createAfterAuthorization(certificate, legalUser);

        verify(auditService).recordSensitiveFileDownloaded(
                certificate.getIkalCompanyId(), certificate.getLegalEntityId(),
                certificate.getBrandId(), legalUser.userId(), certificate.getId(),
                FilePurpose.LEGAL_ENTITY_CERTIFICATE.name());
    }

    @Test
    void signerFailureDoesNotRecordSuccessfulSensitiveDownloadAudit() {
        PrivateDownloadUrlSigner failingSigner = (storageKey, expiresAt) -> {
            throw new IllegalStateException("storage signer unavailable");
        };
        SignedDownloadService service = new SignedDownloadService(
                failingSigner,
                new SignedDownloadProperties(null),
                auditService,
                permissionService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        FileAsset cv = cleanFileAsset(FilePurpose.CV);
        CurrentUser recruiter = user(
                cv.getIkalCompanyId(), Set.of("recruitment.application.read"));

        assertThatThrownBy(() -> service.createAfterAuthorization(cv, recruiter))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("storage signer unavailable");

        verify(auditService, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deniedCertificatePermissionPreventsSigningAndSuccessAudit() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        FileAsset certificate = cleanFileAsset(FilePurpose.LEGAL_ENTITY_CERTIFICATE);
        CurrentUser user = user(certificate.getIkalCompanyId(), Set.of());
        RequiredScope scope = RequiredScope.legalEntity(certificate.getLegalEntityId());
        doThrow(new AccessDeniedException("denied"))
                .when(permissionService)
                .require(user, "legal_entity.certificate.read", scope);

        assertThatThrownBy(() -> service.createAfterAuthorization(certificate, user))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(signer.storageKey).isNull();
        verify(auditService, never()).recordSensitiveFileDownloaded(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void certificateWithoutLegalEntityScopeIsDeniedBeforeSigning() {
        CapturingSigner signer = new CapturingSigner();
        SignedDownloadService service = service(signer);
        UUID companyId = UUID.randomUUID();
        FileAsset certificate = new FileAsset(
                companyId, null, null, "certificate.pdf", "certificate.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 128,
                FilePurpose.LEGAL_ENTITY_CERTIFICATE, null);
        certificate.markVirusScanPassed();

        assertThatThrownBy(() -> service.createAfterAuthorization(
                        certificate,
                        user(companyId, Set.of("legal_entity.certificate.read"))))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Legal entity certificate has no legal entity scope");
        assertThat(signer.storageKey).isNull();
    }

    private SignedDownloadService service(CapturingSigner signer) {
        return new SignedDownloadService(
                signer,
                new SignedDownloadProperties(null),
                auditService,
                permissionService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static CurrentUser user(UUID companyId, Set<String> permissions) {
        return new CurrentUser(
                UUID.randomUUID(), companyId, "download-user", permissions, Set.of());
    }

    private static FileAsset cleanFileAsset() {
        return cleanFileAsset(FilePurpose.EMPLOYEE_DOCUMENT);
    }

    private static FileAsset cleanFileAsset(FilePurpose purpose) {
        FileAsset asset = newFileAsset(purpose);
        asset.markVirusScanPassed();
        return asset;
    }

    private static FileAsset newFileAsset() {
        return newFileAsset(FilePurpose.EMPLOYEE_DOCUMENT);
    }

    private static FileAsset newFileAsset(FilePurpose purpose) {
        UUID legalEntityId = purpose == FilePurpose.EMPLOYEE_DOCUMENT
                || purpose == FilePurpose.LEGAL_ENTITY_CERTIFICATE
                ? UUID.randomUUID()
                : null;
        return new FileAsset(
                java.util.UUID.randomUUID(), legalEntityId, null, "document.pdf", "document.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 128,
                purpose, null);
    }

    private static final class CapturingSigner implements PrivateDownloadUrlSigner {
        private String storageKey;
        private Instant expiresAt;

        @Override
        public URI signPrivateGet(String storageKey, Instant expiresAt) {
            this.storageKey = storageKey;
            this.expiresAt = expiresAt;
            return URI.create("https://storage.example/signed-get");
        }
    }
}
