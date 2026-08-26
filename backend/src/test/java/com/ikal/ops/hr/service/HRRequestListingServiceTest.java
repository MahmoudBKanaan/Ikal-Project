package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.hr.domain.HRRequest;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.domain.HRRequestType;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.repository.HRRequestRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class HRRequestListingServiceTest {
    @Mock private HRRequestRepository requests;
    @Mock private PermissionService permissions;
    @Mock private EmployeeExactScopeAuthorizer employeeScope;

    @Test
    void listsTenantRequestsWithEmployeeAndStatusFilters() throws Exception {
        CurrentUser actor = actor();
        UUID employeeId = UUID.randomUUID();
        HRRequest request = request(actor.ikalCompanyId(), employeeId);
        when(requests.searchAccessible(actor.ikalCompanyId(), employeeId,
                HRRequestStatus.PENDING)).thenReturn(List.of(request));

        List<HRRequestResponse> result = new HRRequestListingService(
                requests, permissions, employeeScope)
                .list(employeeId, HRRequestStatus.PENDING, actor);

        verify(employeeScope).require(employeeId, actor, "hr.request.read");
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().employeeId()).isEqualTo(employeeId);
        assertThat(result.getFirst().type()).isEqualTo(HRRequestType.ANNUAL_LEAVE);
        assertThat(result.getFirst().status()).isEqualTo(HRRequestStatus.PENDING);
    }

    @Test
    void supportsEmptyUnfilteredListing() {
        CurrentUser actor = actor();
        when(requests.searchAccessible(actor.ikalCompanyId(), null, null)).thenReturn(List.of());

        assertThat(new HRRequestListingService(requests, permissions, employeeScope)
                .list(null, null, actor)).isEmpty();
        verify(requests).searchAccessible(actor.ikalCompanyId(), null, null);
    }

    @Test
    void responseContainsSkbFieldsButNotCompanyOrEntityInternals() {
        assertThat(HRRequestResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .contains("employeeId", "type", "title", "description", "status",
                        "reviewedBy", "createdAt", "reviewedAt")
                .doesNotContain("ikalCompanyId", "deletedAt", "version");
    }

    private static HRRequest request(UUID companyId, UUID employeeId) throws Exception {
        HRRequest request = new HRRequest(companyId, employeeId, HRRequestType.ANNUAL_LEAVE,
                "Annual leave", "Family holiday");
        setField(request, BaseEntity.class, "id", UUID.randomUUID());
        setField(request, BaseEntity.class, "createdAt", Instant.parse("2026-07-14T10:00:00Z"));
        return request;
    }

    private static void setField(Object target, Class<?> owner, String name, Object value)
            throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static CurrentUser actor() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-reader",
                Set.of("hr.request.read"), Set.of());
    }
}
