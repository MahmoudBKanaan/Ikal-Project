package com.ikal.ops.complaint.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.ComplaintAttachmentDtos;
import com.ikal.ops.complaint.dto.CustomerComplaintDetail;
import com.ikal.ops.complaint.dto.CustomerComplaintMessage;
import com.ikal.ops.complaint.repository.ComplaintAttachmentRepository;
import com.ikal.ops.complaint.repository.ComplaintReplyRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerComplaintDetailService implements CustomerComplaintDetailService {
    private final CustomerRepository customerRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintReplyRepository replyRepository;
    private final ComplaintAttachmentRepository attachmentRepository;
    private final FileAssetRepository fileRepository;

    public DefaultCustomerComplaintDetailService(
            CustomerRepository customerRepository,
            ComplaintRepository complaintRepository,
            ComplaintReplyRepository replyRepository,
            ComplaintAttachmentRepository attachmentRepository,
            FileAssetRepository fileRepository) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.complaintRepository = Objects.requireNonNull(
                complaintRepository, "complaintRepository is required");
        this.replyRepository = Objects.requireNonNull(replyRepository, "replyRepository is required");
        this.attachmentRepository = Objects.requireNonNull(
                attachmentRepository, "attachmentRepository is required");
        this.fileRepository = Objects.requireNonNull(fileRepository, "fileRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerComplaintDetail get(UUID complaintId, CurrentUser user) {
        OwnedComplaint owned = ownedComplaint(complaintId, user);
        List<CustomerComplaintMessage> messages = visibleMessages(owned);
        var attachments = attachmentRepository
                .findAllByComplaintIdOrderByCreatedAtAsc(complaintId)
                .stream()
                .map(link -> fileRepository
                        .findAccessibleByIdAndIkalCompanyId(link.getFileAssetId(), user.ikalCompanyId())
                        .filter(file -> file.getPurpose() == FilePurpose.COMPLAINT_ATTACHMENT)
                        .filter(file -> !file.isDeleted())
                        .filter(file -> file.hasPassedVirusScan())
                        .map(file -> ComplaintAttachmentDtos.AttachmentResponse.from(link, file))
                        .orElse(null))
                .filter(Objects::nonNull)
                .toList();
        return CustomerComplaintDetail.from(owned.complaint(), messages, attachments);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerComplaintMessage> messages(UUID complaintId, CurrentUser user) {
        return visibleMessages(ownedComplaint(complaintId, user));
    }

    private List<CustomerComplaintMessage> visibleMessages(OwnedComplaint owned) {
        return replyRepository
                .findByComplaintIdAndCustomerVisibleTrueOrderByCreatedAtAscIdAsc(
                        owned.complaint().getId())
                .stream()
                .map(reply -> CustomerComplaintMessage.from(reply, owned.customer().getAppUserId()))
                .toList();
    }

    private OwnedComplaint ownedComplaint(UUID complaintId, CurrentUser user) {
        Objects.requireNonNull(complaintId, "complaintId is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        Complaint complaint = complaintRepository.findByIdAndDeletedAtIsNull(complaintId)
                .filter(value -> value.belongsToCustomer(customer.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        return new OwnedComplaint(customer, complaint);
    }

    private record OwnedComplaint(Customer customer, Complaint complaint) {
    }
}
