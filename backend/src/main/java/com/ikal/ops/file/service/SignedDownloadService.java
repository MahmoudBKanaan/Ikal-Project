package com.ikal.ops.file.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.integration.PrivateDownloadUrlSigner;
import com.ikal.ops.file.integration.SignedDownloadProperties;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.policy.RecruitmentApplicationPiiPolicy;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/** Generates short-lived signed GET URLs after the caller has authorized the file download. */
@Service
public class SignedDownloadService {
    private final PrivateDownloadUrlSigner signer;
    private final SignedDownloadProperties properties;
    private final AuditService auditService;
    private final PermissionService permissionService;
    private final RecruitmentApplicationPiiPolicy applicantPiiPolicy;
    private final Clock clock;

    @Autowired
    public SignedDownloadService(
            PrivateDownloadUrlSigner signer,
            SignedDownloadProperties properties,
            AuditService auditService,
            PermissionService permissionService,
            RecruitmentApplicationPiiPolicy applicantPiiPolicy) {
        this(signer, properties, auditService, permissionService, applicantPiiPolicy,
                Clock.systemUTC());
    }

    SignedDownloadService(
            PrivateDownloadUrlSigner signer,
            SignedDownloadProperties properties,
            AuditService auditService,
            PermissionService permissionService,
            Clock clock) {
        this(signer, properties, auditService, permissionService,
                new RecruitmentApplicationPiiPolicy(permissionService), clock);
    }

    private SignedDownloadService(
            PrivateDownloadUrlSigner signer,
            SignedDownloadProperties properties,
            AuditService auditService,
            PermissionService permissionService,
            RecruitmentApplicationPiiPolicy applicantPiiPolicy,
            Clock clock) {
        this.signer = Objects.requireNonNull(signer, "signer is required");
        this.properties = Objects.requireNonNull(properties, "properties is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.applicantPiiPolicy = Objects.requireNonNull(
                applicantPiiPolicy, "applicantPiiPolicy is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    public SignedDownloadUrl createAfterAuthorization(FileAsset fileAsset, CurrentUser currentUser) {
        FileAsset authorizedAsset = Objects.requireNonNull(fileAsset, "fileAsset is required");
        CurrentUser actor = Objects.requireNonNull(currentUser, "currentUser is required");
        if (authorizedAsset.getPurpose() == com.ikal.ops.file.domain.FilePurpose.CV) {
            applicantPiiPolicy.requireRead(actor, authorizedAsset.getIkalCompanyId());
        } else if (authorizedAsset.getPurpose()
                == com.ikal.ops.file.domain.FilePurpose.EMPLOYEE_DOCUMENT) {
            permissionService.require(
                    actor,
                    "hr.employee.sensitive.read",
                    employeeDocumentScope(authorizedAsset));
        } else if (authorizedAsset.getPurpose()
                == com.ikal.ops.file.domain.FilePurpose.LEGAL_ENTITY_CERTIFICATE) {
            permissionService.require(
                    actor,
                    "legal_entity.certificate.read",
                    legalEntityCertificateScope(authorizedAsset));
        }
        authorizedAsset.requireVirusScanPassedForDownload();
        Instant expiresAt = clock.instant().plus(properties.signedDownloadTtl());
        URI url = Objects.requireNonNull(
                signer.signPrivateGet(authorizedAsset.getStorageKey(), expiresAt),
                "signed download URL is required");
        if (authorizedAsset.getPurpose().requiresSensitiveDownloadAudit()) {
            auditService.recordSensitiveFileDownloaded(
                    authorizedAsset.getIkalCompanyId(),
                    authorizedAsset.getLegalEntityId(),
                    authorizedAsset.getBrandId(),
                    actor.userId(),
                    authorizedAsset.getId(),
                    authorizedAsset.getPurpose().name());
        }
        return new SignedDownloadUrl(url, expiresAt);
    }

    private static RequiredScope employeeDocumentScope(FileAsset fileAsset) {
        if (fileAsset.getLegalEntityId() != null) {
            return RequiredScope.legalEntity(fileAsset.getLegalEntityId());
        }
        if (fileAsset.getBrandId() != null) {
            return RequiredScope.brand(fileAsset.getBrandId());
        }
        throw new AccessDeniedException("Employee document has no authorized scope");
    }

    private static RequiredScope legalEntityCertificateScope(FileAsset fileAsset) {
        if (fileAsset.getLegalEntityId() == null) {
            throw new AccessDeniedException("Legal entity certificate has no legal entity scope");
        }
        return RequiredScope.legalEntity(fileAsset.getLegalEntityId());
    }
}
