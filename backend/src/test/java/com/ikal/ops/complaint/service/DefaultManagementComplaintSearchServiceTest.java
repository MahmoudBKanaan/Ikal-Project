package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.ManagementComplaintSearchCriteria;
import com.ikal.ops.complaint.dto.ManagementComplaintSummary;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultManagementComplaintSearchServiceTest {
    @Mock private ComplaintRepository complaintRepository;
    @Mock private PermissionService permissionService;

    @Test
    void searchesArabicComplaintTextInsideAuthenticatedCompanyWithFilters() {
        CurrentUser manager = manager();
        UUID brandId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();
        PaginationRequest pagination = new PaginationRequest(0, 25);
        ManagementComplaintSearchCriteria criteria = new ManagementComplaintSearchCriteria(
                brandId, customerId, assigneeId, ComplaintCategory.DELIVERY,
                ComplaintStatus.IN_REVIEW, "  تَأَخُّر الـطَّلَب  ");
        Complaint complaint = new Complaint(
                customerId, UUID.randomUUID(), brandId, ComplaintCategory.DELIVERY,
                "تأخر الطلب", "لم يصل الطلب في الوقت المتوقع");
        complaint.markCreated(customerId);
        when(complaintRepository.searchManagementComplaints(
                manager.ikalCompanyId(), brandId, customerId, assigneeId,
                ComplaintCategory.DELIVERY, ComplaintStatus.IN_REVIEW,
                "تاخر الطلب", pagination.toPageable()))
                .thenReturn(new PageImpl<>(java.util.List.of(complaint),
                        pagination.toPageable(), 1));

        PageResponse<ManagementComplaintSummary> result =
                new DefaultManagementComplaintSearchService(
                        complaintRepository, permissionService)
                        .search(criteria, pagination, manager);

        assertThat(result.content()).singleElement().satisfies(row -> {
            assertThat(row.subject()).isEqualTo("تأخر الطلب");
            assertThat(row.descriptionSnippet()).isEqualTo("لم يصل الطلب في الوقت المتوقع");
            assertThat(row.priority().name()).isEqualTo("HIGH");
            assertThat(row.validActions()).isNotEmpty();
        });
        verify(permissionService).require(manager, "complaint.read",
                RequiredScope.ikalCompany(manager.ikalCompanyId()));
        verify(complaintRepository).searchManagementComplaints(
                manager.ikalCompanyId(), brandId, customerId, assigneeId,
                ComplaintCategory.DELIVERY, ComplaintStatus.IN_REVIEW,
                "تاخر الطلب", pagination.toPageable());
    }

    @Test
    void convertsBlankTextToUnfilteredCompanySearch() {
        CurrentUser manager = manager();
        PaginationRequest pagination = PaginationRequest.defaults();
        ManagementComplaintSearchCriteria criteria = new ManagementComplaintSearchCriteria(
                null, null, null, null, null, "  ");
        when(complaintRepository.searchManagementComplaints(
                manager.ikalCompanyId(), null, null, null, null, null, null,
                pagination.toPageable()))
                .thenReturn(new PageImpl<>(java.util.List.of(), pagination.toPageable(), 0));

        assertThat(new DefaultManagementComplaintSearchService(
                complaintRepository, permissionService).search(criteria, pagination, manager)
                .content()).isEmpty();
    }

    @Test
    void deniedManagerCannotSearchOrProbeComplaintData() {
        CurrentUser manager = manager();
        RequiredScope scope = RequiredScope.ikalCompany(manager.ikalCompanyId());
        doThrow(new AccessDeniedException("Missing permission: complaint.read"))
                .when(permissionService).require(manager, "complaint.read", scope);

        assertThatThrownBy(() -> new DefaultManagementComplaintSearchService(
                complaintRepository, permissionService).search(
                        new ManagementComplaintSearchCriteria(
                                null, null, null, null, null, null),
                        PaginationRequest.defaults(), manager))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: complaint.read");

        verify(complaintRepository, never()).searchManagementComplaints(
                any(), any(), any(), any(), any(), any(), any(), any());
    }

    private static CurrentUser manager() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "complaint-manager",
                Set.of("complaint.read"), Set.of());
    }
}
