package com.ikal.ops.file.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.mapper.FileAssetMapper;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Soft-deactivates file metadata and preserves the audit trail. */
@Service
public class FileDeletionService {
    private final FileAssetRepository repository;
    private final FileAssetMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public FileDeletionService(
            FileAssetRepository repository,
            FileAssetMapper mapper,
            PermissionService permissionService,
            AuditService auditService) {
        this.repository = Objects.requireNonNull(repository);
        this.mapper = Objects.requireNonNull(mapper);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.auditService = Objects.requireNonNull(auditService);
    }

    @Transactional
    public FileAssetResponse deactivate(UUID fileId, CurrentUser currentUser) {
        Objects.requireNonNull(fileId, "fileId is required");
        CurrentUser actor = Objects.requireNonNull(currentUser, "currentUser is required");
        FileAsset file = repository
                .findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
        requireDeletePermission(file, actor);
        file.delete(actor.userId());
        auditService.recordFileDeactivated(
                file.getIkalCompanyId(), file.getLegalEntityId(), file.getBrandId(), actor.userId(),
                file.getId(), file.getPurpose().name());
        return mapper.toResponse(file);
    }

    private void requireDeletePermission(FileAsset file, CurrentUser actor) {
        FilePurpose purpose = file.getPurpose();
        if (purpose == FilePurpose.CV) {
            permissionService.require(
                    actor, "recruitment.manage", RequiredScope.ikalCompany(file.getIkalCompanyId()));
        } else if (purpose == FilePurpose.EMPLOYEE_DOCUMENT) {
            permissionService.require(actor, "hr.employee.sensitive.update", employeeScope(file));
        } else if (purpose == FilePurpose.LEGAL_ENTITY_CERTIFICATE) {
            if (file.getLegalEntityId() == null) {
                throw new AccessDeniedException("Legal entity certificate has no legal entity scope");
            }
            permissionService.require(
                    actor, "legal_entity.certificate.manage",
                    RequiredScope.legalEntity(file.getLegalEntityId()));
        } else {
            permissionService.require(
                    actor, "file.manage", RequiredScope.ikalCompany(file.getIkalCompanyId()));
        }
    }

    private static RequiredScope employeeScope(FileAsset file) {
        if (file.getLegalEntityId() != null) {
            return RequiredScope.legalEntity(file.getLegalEntityId());
        }
        if (file.getBrandId() != null) {
            return RequiredScope.brand(file.getBrandId());
        }
        throw new AccessDeniedException("Employee document has no authorized scope");
    }
}
