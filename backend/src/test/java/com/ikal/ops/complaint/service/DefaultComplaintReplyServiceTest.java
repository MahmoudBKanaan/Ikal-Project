package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintReply;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.CreateComplaintReplyCommand;
import com.ikal.ops.complaint.event.CustomerVisibleComplaintReplyCreated;
import com.ikal.ops.complaint.repository.ComplaintReplyRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.context.ApplicationEventPublisher;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultComplaintReplyServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");

    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintReplyRepository replyRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private ComplaintStatusHistoryRecorder historyRecorder;
    @Mock private Brand brand;

    @Test
    void createsCustomerVisibleArabicReplyMovesStatusAndAuditsMetadataOnly() throws Exception {
        CurrentUser manager = manager();
        UUID complaintId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Complaint complaint = complaint(complaintId, brandId);
        when(complaintRepository.findByIdAndDeletedAtIsNull(complaintId))
                .thenReturn(Optional.of(complaint));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(manager.ikalCompanyId())).thenReturn(true);
        when(replyRepository.save(any(ComplaintReply.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ComplaintReply reply = service().reply(
                complaintId,
                new CreateComplaintReplyCommand("جارٍ متابعة الشكوى", true), manager);

        assertThat(reply.getBody()).isEqualTo("جارٍ متابعة الشكوى");
        assertThat(reply.getAuthorUserId()).isEqualTo(manager.userId());
        assertThat(reply.getCreatedAt()).isEqualTo(NOW);
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.WAITING_CUSTOMER);
        verify(auditService).recordComplaintReplied(
                manager.ikalCompanyId(), brandId, manager.userId(), complaintId,
                "OPEN", "WAITING_CUSTOMER", true);
        verify(eventPublisher).publishEvent(new CustomerVisibleComplaintReplyCreated(
                complaintId, complaint.getCustomerId(), manager.userId(), NOW));
    }

    @Test
    void permissionDenialOccursBeforeComplaintLookup() {
        CurrentUser manager = manager();
        RequiredScope scope = RequiredScope.ikalCompany(manager.ikalCompanyId());
        doThrow(new AccessDeniedException("Missing permission: complaint.manage"))
                .when(permissionService).require(manager, "complaint.manage", scope);

        assertThatThrownBy(() -> service().reply(
                        UUID.randomUUID(), new CreateComplaintReplyCommand("Reply", true), manager))
                .isInstanceOf(AccessDeniedException.class);
        verify(complaintRepository, never()).findByIdAndDeletedAtIsNull(any());
        verify(replyRepository, never()).save(any());
        verify(auditService, never()).recordComplaintReplied(
                any(), any(), any(), any(), any(), any(),
                org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void internalReplyAndGuestComplaintDoNotPublishCustomerNotificationEvent() throws Exception {
        CurrentUser manager = manager();
        UUID brandId = UUID.randomUUID();
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(manager.ikalCompanyId())).thenReturn(true);
        when(replyRepository.save(any(ComplaintReply.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UUID internalComplaintId = UUID.randomUUID();
        Complaint internalComplaint = complaint(internalComplaintId, brandId);
        when(complaintRepository.findByIdAndDeletedAtIsNull(internalComplaintId))
                .thenReturn(Optional.of(internalComplaint));
        service().reply(internalComplaintId,
                new CreateComplaintReplyCommand("Internal investigation note", false), manager);

        UUID guestComplaintId = UUID.randomUUID();
        Complaint guestComplaint = complaint(guestComplaintId, brandId, null);
        when(complaintRepository.findByIdAndDeletedAtIsNull(guestComplaintId))
                .thenReturn(Optional.of(guestComplaint));
        service().reply(guestComplaintId,
                new CreateComplaintReplyCommand("Public guest reply", true), manager);

        verify(eventPublisher, never()).publishEvent(
                any(CustomerVisibleComplaintReplyCreated.class));
    }

    @Test
    void internalReplyResumesWaitingCustomerComplaintIntoReview() throws Exception {
        CurrentUser manager = manager();
        UUID complaintId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Complaint complaint = complaint(complaintId, brandId);
        complaint.transitionTo(ComplaintStatus.WAITING_CUSTOMER, NOW.minusSeconds(60));
        when(complaintRepository.findByIdAndDeletedAtIsNull(complaintId))
                .thenReturn(Optional.of(complaint));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(manager.ikalCompanyId())).thenReturn(true);
        when(replyRepository.save(any(ComplaintReply.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service().reply(complaintId,
                new CreateComplaintReplyCommand("Customer response reviewed", false), manager);

        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.IN_REVIEW);
        assertThat(complaint.getClosedAt()).isNull();
        verify(complaintRepository).save(complaint);
        verify(auditService).recordComplaintReplied(
                manager.ikalCompanyId(), brandId, manager.userId(), complaintId,
                "WAITING_CUSTOMER", "IN_REVIEW", false);
        verify(eventPublisher, never()).publishEvent(
                any(CustomerVisibleComplaintReplyCreated.class));
    }

    @Test
    void resolvedRejectedAndClosedComplaintsRejectRepliesWithoutSideEffects()
            throws Exception {
        CurrentUser manager = manager();
        UUID brandId = UUID.randomUUID();
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(manager.ikalCompanyId())).thenReturn(true);

        for (ComplaintStatus terminal : Set.of(
                ComplaintStatus.RESOLVED,
                ComplaintStatus.REJECTED,
                ComplaintStatus.CLOSED)) {
            UUID complaintId = UUID.randomUUID();
            Complaint complaint = complaint(complaintId, brandId);
            if (terminal == ComplaintStatus.RESOLVED) {
                complaint.transitionTo(ComplaintStatus.IN_REVIEW, NOW.minusSeconds(120));
                complaint.transitionTo(ComplaintStatus.RESOLVED, NOW.minusSeconds(60));
            } else {
                complaint.transitionTo(terminal, NOW.minusSeconds(60));
            }
            when(complaintRepository.findByIdAndDeletedAtIsNull(complaintId))
                    .thenReturn(Optional.of(complaint));

            assertThatThrownBy(() -> service().reply(complaintId,
                            new CreateComplaintReplyCommand("Late reply", true), manager))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("terminal complaint cannot be replied to");
            assertThat(complaint.getStatus()).isEqualTo(terminal);
        }

        verify(replyRepository, never()).save(any());
        verify(complaintRepository, never()).save(any());
        verify(auditService, never()).recordComplaintReplied(
                any(), any(), any(), any(), any(), any(),
                org.mockito.ArgumentMatchers.anyBoolean());
        verify(eventPublisher, never()).publishEvent(
                any(CustomerVisibleComplaintReplyCreated.class));
    }

    private DefaultComplaintReplyService service() {
        return new DefaultComplaintReplyService(
                complaintRepository, replyRepository, brandRepository, permissionService,
                auditService, eventPublisher, historyRecorder, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static CurrentUser manager() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "complaint-manager",
                Set.of("complaint.manage"), Set.of());
    }

    private static Complaint complaint(UUID complaintId, UUID brandId) throws Exception {
        return complaint(complaintId, brandId, UUID.randomUUID());
    }

    private static Complaint complaint(UUID complaintId, UUID brandId, UUID customerId)
            throws Exception {
        Complaint complaint = new Complaint(
                customerId, null, brandId, ComplaintCategory.OTHER,
                "Subject", "Description");
        Field id = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(complaint, complaintId);
        return complaint;
    }
}
