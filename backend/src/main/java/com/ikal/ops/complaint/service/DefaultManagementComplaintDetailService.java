package com.ikal.ops.complaint.service;

import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.ComplaintAttachmentDtos;
import com.ikal.ops.complaint.dto.ManagementComplaintDetail;
import com.ikal.ops.complaint.dto.ManagementComplaintMessage;
import com.ikal.ops.complaint.dto.ManagementComplaintStatusHistoryEntry;
import com.ikal.ops.complaint.repository.ComplaintAttachmentRepository;
import com.ikal.ops.complaint.repository.ComplaintReplyRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.complaint.repository.ComplaintStatusHistoryRepository;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultManagementComplaintDetailService implements ManagementComplaintDetailService {
    private final ComplaintRepository complaintRepository;
    private final ComplaintAttachmentRepository attachmentRepository;
    private final ComplaintReplyRepository replyRepository;
    private final ComplaintStatusHistoryRepository historyRepository;
    private final FileAssetRepository fileRepository;
    private final CustomerRepository customerRepository;
    private final BrandRepository brandRepository;
    private final PermissionService permissionService;

    public DefaultManagementComplaintDetailService(
            ComplaintRepository complaintRepository,
            ComplaintAttachmentRepository attachmentRepository,
            ComplaintReplyRepository replyRepository,
            ComplaintStatusHistoryRepository historyRepository,
            FileAssetRepository fileRepository,
            CustomerRepository customerRepository,
            BrandRepository brandRepository,
            PermissionService permissionService) {
        this.complaintRepository = Objects.requireNonNull(complaintRepository);
        this.attachmentRepository = Objects.requireNonNull(attachmentRepository);
        this.replyRepository = Objects.requireNonNull(replyRepository);
        this.historyRepository = Objects.requireNonNull(historyRepository);
        this.fileRepository = Objects.requireNonNull(fileRepository);
        this.customerRepository = Objects.requireNonNull(customerRepository);
        this.brandRepository = Objects.requireNonNull(brandRepository);
        this.permissionService = Objects.requireNonNull(permissionService);
    }

    @Override
    @Transactional(readOnly = true)
    public ManagementComplaintDetail get(UUID complaintId, CurrentUser user) {
        Objects.requireNonNull(complaintId, "complaintId is required");
        Objects.requireNonNull(user, "user is required");
        permissionService.require(user, "complaint.read",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        Complaint complaint = complaintRepository.findByIdAndDeletedAtIsNull(complaintId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        brandRepository.findAccessibleById(complaint.getBrandId())
                .filter(brand -> brand.belongsToIkalCompany(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        if (ComplaintBrandAccess.requiresBrandScope(user)) {
            permissionService.require(user, "complaint.read",
                    RequiredScope.brand(complaint.getBrandId()));
        }
        var customer = complaint.getCustomerId() == null
                ? null
                : customerRepository.findByIdAndDeletedAtIsNull(complaint.getCustomerId())
                        .filter(value -> value.getIkalCompanyId().equals(user.ikalCompanyId()))
                        .orElse(null);
        var messages = replyRepository
                .findByComplaintIdOrderByCreatedAtAscIdAsc(complaintId)
                .stream()
                .map(ManagementComplaintMessage::from)
                .toList();
        var statusHistory = historyRepository
                .findByComplaintIdOrderByChangedAtAscIdAsc(complaintId)
                .stream()
                .map(ManagementComplaintStatusHistoryEntry::from)
                .toList();
        var attachmentDetails = attachmentRepository
                .findAllByComplaintIdOrderByCreatedAtAsc(complaintId)
                .stream()
                .map(link -> {
                    var file = fileRepository
                            .findAccessibleByIdAndIkalCompanyId(
                                    link.getFileAssetId(), user.ikalCompanyId())
                            .filter(value -> value.getPurpose() == FilePurpose.COMPLAINT_ATTACHMENT)
                            .filter(value -> !value.isDeleted())
                            .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("attachment"));
                    return ComplaintAttachmentDtos.AttachmentResponse.from(link, file);
                })
                .toList();
        return ManagementComplaintDetail.from(
                complaint, customer, messages, statusHistory, attachmentDetails);
    }
}
