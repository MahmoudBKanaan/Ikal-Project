package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.HRRequest;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.domain.HRRequestType;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.repository.HRRequestRepository;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class HRRequestRejectionServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T18:00:00Z");
    @Mock private HRRequestRepository requests;
    @Mock private PermissionService permissions;
    @Mock private AuditService audit;

    @Test
    void rejectsPendingTenantRequestWithAuthenticatedReviewerAndPiiFreeAudit() throws Exception {
        CurrentUser actor = actor();
        HRRequest request = request(actor.ikalCompanyId());
        when(requests.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                request.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(request));

        HRRequestResponse result = service().reject(request.getId(), actor);

        verify(permissions).require(actor, "hr.request.manage",
                RequiredScope.ikalCompany(actor.ikalCompanyId()));
        assertThat(result.status()).isEqualTo(HRRequestStatus.REJECTED);
        assertThat(result.reviewedBy()).isEqualTo(actor.userId());
        assertThat(result.reviewedAt()).isEqualTo(NOW);
        ArgumentCaptor<AuditCommand> command = ArgumentCaptor.forClass(AuditCommand.class);
        verify(audit).record(command.capture());
        assertThat(command.getValue().action()).isEqualTo("hr.request.rejected");
        assertThat(command.getValue().detailsJson()).isNull();
        assertThat(command.getValue().toString())
                .doesNotContain(request.getTitle(), request.getDescription());
    }

    @Test
    void rejectsApprovedRejectedOrCancelledRequestWithoutFalseAudit() throws Exception {
        CurrentUser actor = actor();
        HRRequest request = request(actor.ikalCompanyId());
        request.approve(UUID.randomUUID(), NOW.minusSeconds(60));
        when(requests.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                request.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> service().reject(request.getId(), actor))
                .isInstanceOf(IllegalStateException.class);
        verify(audit, never()).record(any());
    }

    @Test
    void missingDeletedOrCrossTenantRequestIsNonEnumeratingAndNotAudited() {
        CurrentUser actor = actor();
        UUID id = UUID.randomUUID();
        when(requests.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().reject(id, actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("hr_request.not_found_or_access_denied");
        verify(audit, never()).record(any());
    }

    private HRRequestRejectionService service() {
        return new HRRequestRejectionService(requests, permissions, audit,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static HRRequest request(UUID companyId) throws Exception {
        HRRequest request = new HRRequest(companyId, UUID.randomUUID(), HRRequestType.OTHER,
                "Private title", "Private employee request description");
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(request, UUID.randomUUID());
        return request;
    }

    private static CurrentUser actor() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-manager",
                Set.of("hr.request.manage"), Set.of());
    }
}
