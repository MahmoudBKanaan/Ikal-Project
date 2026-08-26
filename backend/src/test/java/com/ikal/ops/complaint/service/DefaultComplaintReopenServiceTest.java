package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.ReopenComplaintCommand;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultComplaintReopenServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");

    @Mock private ComplaintRepository complaintRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private ComplaintStatusHistoryRecorder historyRecorder;
    @Mock private Brand brand;

    private DefaultComplaintReopenService service;
    private CurrentUser manager;
    private Complaint complaint;
    private UUID complaintId;
    private UUID brandId;

    @BeforeEach
    void setUp() throws Exception {
        manager = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "complaint-manager",
                Set.of("complaint.manage"), Set.of());
        complaintId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        complaint = new Complaint(
                UUID.randomUUID(), null, brandId, ComplaintCategory.OTHER,
                "Subject", "Description");
        Field id = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(complaint, complaintId);
        Instant earlier = NOW.minusSeconds(60);
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, earlier);
        complaint.transitionTo(ComplaintStatus.RESOLVED, earlier);
        service = new DefaultComplaintReopenService(
                complaintRepository, brandRepository, permissionService, auditService,
                historyRecorder, Clock.fixed(NOW, ZoneOffset.UTC));
        org.mockito.Mockito.lenient()
                .when(complaintRepository.findByIdAndDeletedAtIsNull(complaintId))
                .thenReturn(Optional.of(complaint));
        org.mockito.Mockito.lenient().when(brandRepository.findAccessibleById(brandId))
                .thenReturn(Optional.of(brand));
        org.mockito.Mockito.lenient()
                .when(brand.belongsToIkalCompany(manager.ikalCompanyId())).thenReturn(true);
        org.mockito.Mockito.lenient().when(complaintRepository.save(complaint))
                .thenReturn(complaint);
    }

    @Test
    void reopensResolvedComplaintIntoReviewAndAuditsWithoutComplaintText() {
        Complaint result = service.reopen(
                complaintId, new ReopenComplaintCommand(" Customer provided extra evidence "), manager);

        assertThat(result.getStatus()).isEqualTo(ComplaintStatus.IN_REVIEW);
        assertThat(result.getClosedAt()).isNull();
        verify(historyRecorder).record(
                complaint, ComplaintStatus.RESOLVED, ComplaintStatus.IN_REVIEW,
                manager.userId(), "Customer provided extra evidence", NOW);
        verify(auditService).recordComplaintReopened(
                manager.ikalCompanyId(), brandId, manager.userId(), complaintId,
                "RESOLVED", "IN_REVIEW", "Customer provided extra evidence");
    }

    @Test
    void closedComplaintCannotBeReopened() {
        complaint.transitionTo(ComplaintStatus.CLOSED, NOW.minusSeconds(30));
        assertThatThrownBy(() -> service.reopen(
                        complaintId, new ReopenComplaintCommand("Reopen"), manager))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("complaint cannot be reopened from current status");
        verify(complaintRepository, never()).save(any());
        verify(auditService, never()).recordComplaintReopened(
                any(), any(), any(), any(), any(), any(), any());
    }
}
