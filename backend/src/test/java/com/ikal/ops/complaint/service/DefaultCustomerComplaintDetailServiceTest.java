package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintAttachment;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintReply;
import com.ikal.ops.complaint.repository.ComplaintAttachmentRepository;
import com.ikal.ops.complaint.repository.ComplaintReplyRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerComplaintDetailServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintReplyRepository replyRepository;
    @Mock private ComplaintAttachmentRepository attachmentRepository;
    @Mock private FileAssetRepository fileRepository;
    @Mock private Customer customer;

    @Test
    void returnsCustomerVisibleThreadAndCleanAttachmentsOnly() throws Exception {
        CurrentUser user = user();
        UUID customerId = UUID.randomUUID();
        UUID complaintId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Complaint complaint = new Complaint(
                customerId, null, brandId, ComplaintCategory.SERVICE, "Subject", "Description");
        setId(complaint, complaintId);
        ComplaintReply visible = new ComplaintReply(
                complaintId, UUID.randomUUID(), "We are looking into this", true,
                Instant.parse("2026-07-14T12:01:00Z"));
        ComplaintReply staffOnly = new ComplaintReply(
                complaintId, UUID.randomUUID(), "Internal note with phone +966501234567", false,
                Instant.parse("2026-07-14T12:02:00Z"));
        UUID cleanFileId = UUID.randomUUID();
        UUID pendingFileId = UUID.randomUUID();
        ComplaintAttachment cleanLink = new ComplaintAttachment(complaintId, cleanFileId);
        ComplaintAttachment pendingLink = new ComplaintAttachment(complaintId, pendingFileId);
        ReflectionTestUtils.setField(cleanLink, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(pendingLink, "id", UUID.randomUUID());
        FileAsset clean = new FileAsset(user.ikalCompanyId(), null, null,
                "evidence.png", "evidence.png",
                "files/00000000-0000-4000-8000-000000000123",
                "image/png", 128, FilePurpose.COMPLAINT_ATTACHMENT, user.userId());
        ReflectionTestUtils.setField(clean, "id", cleanFileId);
        clean.markVirusScanPassed();
        FileAsset pending = new FileAsset(user.ikalCompanyId(), null, null,
                "pending.png", "pending.png",
                "files/00000000-0000-4000-8000-000000000124",
                "image/png", 64, FilePurpose.COMPLAINT_ATTACHMENT, user.userId());
        ReflectionTestUtils.setField(pending, "id", pendingFileId);

        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(customer.getAppUserId()).thenReturn(user.userId());
        when(complaintRepository.findByIdAndDeletedAtIsNull(complaintId))
                .thenReturn(Optional.of(complaint));
        when(replyRepository.findByComplaintIdAndCustomerVisibleTrueOrderByCreatedAtAscIdAsc(complaintId))
                .thenReturn(List.of(visible));
        when(attachmentRepository.findAllByComplaintIdOrderByCreatedAtAsc(complaintId))
                .thenReturn(List.of(cleanLink, pendingLink));
        when(fileRepository.findAccessibleByIdAndIkalCompanyId(cleanFileId, user.ikalCompanyId()))
                .thenReturn(Optional.of(clean));
        when(fileRepository.findAccessibleByIdAndIkalCompanyId(pendingFileId, user.ikalCompanyId()))
                .thenReturn(Optional.of(pending));

        var detail = service().get(complaintId, user);
        var messages = service().messages(complaintId, user);

        assertThat(detail.status()).isEqualTo("OPEN");
        assertThat(detail.messages()).extracting(message -> message.body())
                .containsExactly("We are looking into this")
                .doesNotContain(staffOnly.getBody());
        assertThat(messages).hasSize(1);
        assertThat(detail.attachments()).singleElement().satisfies(attachment -> {
            assertThat(attachment.downloadable()).isTrue();
            assertThat(attachment.filename()).isEqualTo("evidence.png");
        });
    }

    @Test
    void concealsOtherCustomersComplaint() {
        CurrentUser user = user();
        UUID complaintId = UUID.randomUUID();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(UUID.randomUUID());
        when(complaintRepository.findByIdAndDeletedAtIsNull(complaintId))
                .thenReturn(Optional.of(new Complaint(
                        UUID.randomUUID(), null, UUID.randomUUID(), ComplaintCategory.OTHER,
                        "Subject", "Description")));

        assertThatThrownBy(() -> service().get(complaintId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    private DefaultCustomerComplaintDetailService service() {
        return new DefaultCustomerComplaintDetailService(
                customerRepository, complaintRepository, replyRepository,
                attachmentRepository, fileRepository);
    }

    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
    }

    private static void setId(Complaint complaint, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(complaint, id);
    }
}
