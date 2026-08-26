package com.ikal.ops.complaint.service;

import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.repository.ComplaintAttachmentRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.service.SignedDownloadService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Scoped management access to private complaint evidence. */
@Service
public class ManagementComplaintAttachmentService {
    private final ComplaintRepository complaints;
    private final ComplaintAttachmentRepository attachments;
    private final FileAssetRepository files;
    private final BrandRepository brands;
    private final PermissionService permissions;
    private final SignedDownloadService signedDownloads;

    public ManagementComplaintAttachmentService(
            ComplaintRepository complaints,
            ComplaintAttachmentRepository attachments,
            FileAssetRepository files,
            BrandRepository brands,
            PermissionService permissions,
            SignedDownloadService signedDownloads) {
        this.complaints = Objects.requireNonNull(complaints);
        this.attachments = Objects.requireNonNull(attachments);
        this.files = Objects.requireNonNull(files);
        this.brands = Objects.requireNonNull(brands);
        this.permissions = Objects.requireNonNull(permissions);
        this.signedDownloads = Objects.requireNonNull(signedDownloads);
    }

    @Transactional(readOnly = true)
    public SignedDownloadUrl createDownloadUrl(
            UUID complaintId, UUID attachmentId, CurrentUser actor) {
        Objects.requireNonNull(complaintId, "complaintId is required");
        Objects.requireNonNull(attachmentId, "attachmentId is required");
        Objects.requireNonNull(actor, "actor is required");
        permissions.require(actor, "complaint.read",
                RequiredScope.ikalCompany(actor.ikalCompanyId()));
        Complaint complaint = complaints.findByIdAndDeletedAtIsNull(complaintId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        brands.findAccessibleById(complaint.getBrandId())
                .filter(brand -> brand.belongsToIkalCompany(actor.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        if (ComplaintBrandAccess.requiresBrandScope(actor)) {
            permissions.require(actor, "complaint.read", RequiredScope.brand(complaint.getBrandId()));
        }
        var attachment = attachments.findByIdAndComplaintId(attachmentId, complaintId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("attachment"));
        var file = files.findAccessibleByIdAndIkalCompanyId(
                        attachment.getFileAssetId(), actor.ikalCompanyId())
                .filter(value -> value.getPurpose() == FilePurpose.COMPLAINT_ATTACHMENT)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("attachment"));
        return signedDownloads.createAfterAuthorization(file, actor);
    }
}
