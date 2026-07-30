package com.ikal.ops.file.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tenant-safe lookup and authorization boundary for issuing private download URLs. */
@Service
public class FileDownloadUrlService {
    private final FileAssetRepository repository;
    private final SignedDownloadService signedDownloadService;
    private final PermissionService permissionService;

    public FileDownloadUrlService(
            FileAssetRepository repository,
            SignedDownloadService signedDownloadService,
            PermissionService permissionService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.signedDownloadService = Objects.requireNonNull(
                signedDownloadService, "signedDownloadService is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
    }

    @Transactional(readOnly = true)
    public SignedDownloadUrl create(UUID fileId, CurrentUser currentUser) {
        Objects.requireNonNull(fileId, "fileId is required");
        CurrentUser actor = Objects.requireNonNull(currentUser, "currentUser is required");
        FileAsset file = repository
                .findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
        if (!file.getPurpose().requiresSensitiveDownloadAudit()) {
            permissionService.require(
                    actor, "file.read", RequiredScope.ikalCompany(actor.ikalCompanyId()));
        }
        return signedDownloadService.createAfterAuthorization(file, actor);
    }
}
