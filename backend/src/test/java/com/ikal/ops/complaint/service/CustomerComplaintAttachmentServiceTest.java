package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintAttachment;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.dto.ComplaintAttachmentDtos;
import com.ikal.ops.complaint.repository.ComplaintAttachmentRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.integration.FileMalwareScanner;
import com.ikal.ops.file.integration.PrivateObjectMetadataReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import com.ikal.ops.file.service.SignedUploadService;
import com.ikal.ops.security.CurrentUser;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerComplaintAttachmentServiceTest {
    @Mock private CustomerRepository customers;
    @Mock private ComplaintRepository complaints;
    @Mock private ComplaintAttachmentRepository attachments;
    @Mock private FileUploadTicketRepository tickets;
    @Mock private FileAssetRepository files;
    @Mock private SignedUploadService signedUploads;
    @Mock private PrivateObjectMetadataReader metadataReader;

    private CurrentUser actor;
    private Customer customer;
    private CustomerComplaintAttachmentService service;

    @BeforeEach
    void setUp() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        actor = new CurrentUser(userId, companyId, "customer", Set.of(), Set.of());
        customer = new Customer(companyId, userId, "Customer", "+966500000001", null);
        ReflectionTestUtils.setField(customer, "id", UUID.randomUUID());
        service = new CustomerComplaintAttachmentService(
                customers, complaints, attachments, tickets, files, signedUploads,
                metadataReader, Optional.of((FileMalwareScanner) FileAsset::markVirusScanPassed));
    }

    @Test
    void linksOnlyCleanSelfOwnedFilesToSelfOwnedComplaints() {
        UUID complaintId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        Complaint complaint = new Complaint(customer.getId(), null, UUID.randomUUID(),
                ComplaintCategory.SERVICE, "Damaged package", "The package was damaged");
        FileAsset file = attachmentFile(fileId, actor.userId());
        file.markVirusScanPassed();
        when(customers.findByAppUserIdAndDeletedAtIsNull(actor.userId()))
                .thenReturn(Optional.of(customer));
        when(complaints.findByIdAndDeletedAtIsNull(complaintId)).thenReturn(Optional.of(complaint));
        when(attachments.countByComplaintId(complaintId)).thenReturn(0L);
        when(files.findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId()))
                .thenReturn(Optional.of(file));
        when(attachments.existsByFileAssetId(fileId)).thenReturn(false);
        when(attachments.save(any(ComplaintAttachment.class))).thenAnswer(invocation -> {
            ComplaintAttachment value = invocation.getArgument(0);
            ReflectionTestUtils.setField(value, "id", UUID.randomUUID());
            return value;
        });

        var result = service.attach(complaintId,
                new ComplaintAttachmentDtos.AttachRequest(fileId), actor);

        assertThat(result.fileAssetId()).isEqualTo(fileId);
        assertThat(result.filename()).isEqualTo("receipt.pdf");
        verify(attachments).save(any(ComplaintAttachment.class));
    }

    @Test
    void rejectsPendingScansAndFilesOwnedByAnotherUser() {
        UUID complaintId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        Complaint complaint = new Complaint(customer.getId(), null, UUID.randomUUID(),
                ComplaintCategory.SERVICE, "Damaged package", "The package was damaged");
        when(customers.findByAppUserIdAndDeletedAtIsNull(actor.userId()))
                .thenReturn(Optional.of(customer));
        when(complaints.findByIdAndDeletedAtIsNull(complaintId)).thenReturn(Optional.of(complaint));
        when(attachments.countByComplaintId(complaintId)).thenReturn(0L);
        when(files.findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId()))
                .thenReturn(Optional.of(attachmentFile(fileId, UUID.randomUUID())));

        assertThatThrownBy(() -> service.attach(complaintId,
                new ComplaintAttachmentDtos.AttachRequest(fileId), actor))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class);
        verify(attachments, never()).save(any());
    }

    @Test
    void enforcesAttachmentCountAndUploadTypeLimits() {
        UUID complaintId = UUID.randomUUID();
        Complaint complaint = new Complaint(customer.getId(), null, UUID.randomUUID(),
                ComplaintCategory.SERVICE, "Damaged package", "The package was damaged");
        when(customers.findByAppUserIdAndDeletedAtIsNull(actor.userId()))
                .thenReturn(Optional.of(customer));
        when(complaints.findByIdAndDeletedAtIsNull(complaintId)).thenReturn(Optional.of(complaint));
        when(attachments.countByComplaintId(complaintId)).thenReturn(3L);
        assertThatThrownBy(() -> service.attach(complaintId,
                new ComplaintAttachmentDtos.AttachRequest(UUID.randomUUID()), actor))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("at most 3");
        assertThatThrownBy(() -> service.requestUpload(
                new ComplaintAttachmentDtos.UploadRequest("script.js", "application/javascript", 12), actor))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private FileAsset attachmentFile(UUID id, UUID owner) {
        FileAsset file = new FileAsset(actor.ikalCompanyId(), null, null,
                "receipt.pdf", "receipt.pdf",
                "files/00000000-0000-4000-8000-000000000123", "application/pdf", 128,
                FilePurpose.COMPLAINT_ATTACHMENT, owner);
        ReflectionTestUtils.setField(file, "id", id);
        return file;
    }
}
