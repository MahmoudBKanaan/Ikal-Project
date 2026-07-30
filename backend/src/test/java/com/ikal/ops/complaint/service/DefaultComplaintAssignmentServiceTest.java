package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.repository.AppUserRepository;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultComplaintAssignmentServiceTest {
    @Mock private ComplaintRepository complaintRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private AppUserRepository appUserRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private Brand brand;
    @Mock private AppUser assignee;

    private DefaultComplaintAssignmentService service;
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
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(complaint, complaintId);
        service = new DefaultComplaintAssignmentService(
                complaintRepository, brandRepository, appUserRepository,
                permissionService, auditService);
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
    void assignsActiveInternalCompanyUserAndAuditsChange() {
        UUID assigneeId = UUID.randomUUID();
        when(appUserRepository.findAccessibleById(assigneeId, manager.ikalCompanyId()))
                .thenReturn(Optional.of(assignee));
        when(assignee.getId()).thenReturn(assigneeId);
        when(assignee.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(assignee.getUserType()).thenReturn(UserType.INTERNAL);

        Complaint result = service.assign(complaintId, assigneeId, manager);

        assertThat(result.getAssignedTo()).isEqualTo(assigneeId);
        assertThat(result.getUpdatedBy()).isEqualTo(manager.userId());
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("complaint.assigned");
        assertThat(audit.getValue().resourceId()).isEqualTo(complaintId);
        assertThat(audit.getValue().brandId()).isEqualTo(brandId);
        assertThat(audit.getValue().detailsJson()).contains(assigneeId.toString());
    }

    @Test
    void unassignsComplaintAndAuditsChange() {
        complaint.assignTo(UUID.randomUUID());

        Complaint result = service.unassign(complaintId, manager);

        assertThat(result.getAssignedTo()).isNull();
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("complaint.unassigned");
        assertThat(audit.getValue().detailsJson()).isEqualTo("{\"assigneeUserId\":null}");
    }

    @Test
    void rejectsDisabledAssigneeWithoutSaving() {
        UUID assigneeId = UUID.randomUUID();
        when(appUserRepository.findAccessibleById(assigneeId, manager.ikalCompanyId()))
                .thenReturn(Optional.of(assignee));
        when(assignee.getStatus()).thenReturn(UserStatus.DISABLED);

        assertThatThrownBy(() -> service.assign(complaintId, assigneeId, manager))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(complaintRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void rejectsCustomerIdentityAsComplaintAssignee() {
        UUID assigneeId = UUID.randomUUID();
        when(appUserRepository.findAccessibleById(assigneeId, manager.ikalCompanyId()))
                .thenReturn(Optional.of(assignee));
        when(assignee.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(assignee.getUserType()).thenReturn(UserType.CUSTOMER);

        assertThatThrownBy(() -> service.assign(complaintId, assigneeId, manager))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(complaintRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void permissionDeniedBeforeComplaintOrAssigneeLookup() {
        RequiredScope scope = RequiredScope.ikalCompany(manager.ikalCompanyId());
        doThrow(new AccessDeniedException("Missing permission: complaint.manage"))
                .when(permissionService).require(manager, "complaint.manage", scope);

        assertThatThrownBy(() -> service.assign(
                        complaintId, UUID.randomUUID(), manager))
                .isInstanceOf(AccessDeniedException.class);
        verify(complaintRepository, never()).findByIdAndDeletedAtIsNull(any());
        verify(appUserRepository, never()).findAccessibleById(any(), any());
    }
}
