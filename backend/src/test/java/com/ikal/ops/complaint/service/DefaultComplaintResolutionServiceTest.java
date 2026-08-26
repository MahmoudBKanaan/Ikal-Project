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
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.ResolveComplaintCommand;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultComplaintResolutionServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");

    @Mock private ComplaintRepository complaintRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private ComplaintStatusHistoryRecorder historyRecorder;
    @Mock private Brand brand;

    private DefaultComplaintResolutionService service;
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
        service = new DefaultComplaintResolutionService(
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
    void resolvesWaitingComplaintAndAuditsArabicReason() {
        complaint.transitionTo(ComplaintStatus.WAITING_CUSTOMER, NOW.minusSeconds(60));

        Complaint result = service.resolve(
                complaintId, new ResolveComplaintCommand(" تم حل المشكلة "), manager);

        assertThat(result.getStatus()).isEqualTo(ComplaintStatus.RESOLVED);
        assertThat(result.getClosedAt()).isNull();
        assertThat(result.getUpdatedBy()).isEqualTo(manager.userId());
        verify(complaintRepository).save(complaint);
        verify(auditService).recordComplaintClosed(
                manager.ikalCompanyId(), brandId, manager.userId(), complaintId,
                "WAITING_CUSTOMER", "RESOLVED", "تم حل المشكلة");
    }

    @Test
    void openComplaintMustEnterReviewBeforeResolution() {
        assertThatThrownBy(() -> service.resolve(
                        complaintId, new ResolveComplaintCommand("Resolved"), manager))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("complaint cannot be resolved from current status");
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.OPEN);
        verify(complaintRepository, never()).save(any());
        verify(auditService, never()).recordComplaintClosed(
                any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void permissionDeniedBeforeReasonValidationOrComplaintLookup() {
        RequiredScope scope = RequiredScope.ikalCompany(manager.ikalCompanyId());
        doThrow(new AccessDeniedException("Missing permission: complaint.manage"))
                .when(permissionService).require(manager, "complaint.manage", scope);

        assertThatThrownBy(() -> service.resolve(
                        complaintId, new ResolveComplaintCommand(" "), manager))
                .isInstanceOf(AccessDeniedException.class);
        verify(complaintRepository, never()).findByIdAndDeletedAtIsNull(any());
    }

    @Test
    void unsafeReasonDoesNotChangeOrPersistReviewedComplaint() {
        complaint.transitionTo(ComplaintStatus.IN_REVIEW, NOW.minusSeconds(60));

        assertThatThrownBy(() -> service.resolve(
                        complaintId, new ResolveComplaintCommand("<script>x</script>"), manager))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is invalid");
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.IN_REVIEW);
        verify(complaintRepository, never()).save(any());
    }
}
