package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ikal.ops.audit.AuditService;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class ApplicantSelfAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void applicantCanReadOwnApplicationStatusWhenLoginPermissionIsEnabled() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser applicant = applicant(
                appUserId,
                Set.of("recruitment.application.read"),
                Set.of());
        RequiredScope scope = RequiredScope.self(appUserId);
        PermissionService service = service();

        assertThat(service.hasPermission(applicant, "recruitment.application.read", scope)).isTrue();
        service.require(applicant, "recruitment.application.read", scope);

        verify(auditService, never())
                .recordPermissionDenied(applicant, "recruitment.application.read", scope);
    }

    @Test
    void applicantLoginDisabledMeansOwnStatusPermissionIsDenied() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser applicant = applicant(appUserId, Set.of(), Set.of());

        assertThat(service().hasPermission(
                        applicant,
                        "recruitment.application.read",
                        RequiredScope.self(appUserId)))
                .isFalse();
    }

    @Test
    void applicantCannotReadAnotherApplicantsStatusAndAttemptIsAudited() {
        CurrentUser applicant = applicant(
                UUID.randomUUID(),
                Set.of("recruitment.application.read"),
                Set.of());
        RequiredScope otherApplicant = RequiredScope.self(UUID.randomUUID());
        PermissionService service = service();

        assertThat(service.hasPermission(applicant, "recruitment.application.read", otherApplicant)).isFalse();
        assertThatThrownBy(() -> service.require(
                        applicant,
                        "recruitment.application.read",
                        otherApplicant))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: recruitment.application.read");

        verify(auditService)
                .recordPermissionDenied(applicant, "recruitment.application.read", otherApplicant);
    }

    @Test
    void selfReadPermissionDoesNotGrantApplicationManagement() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser applicant = applicant(
                appUserId,
                Set.of("recruitment.application.read"),
                Set.of());

        assertThat(service().hasPermission(
                        applicant,
                        "recruitment.application.manage",
                        RequiredScope.self(appUserId)))
                .isFalse();
    }

    @Test
    void forgedStoredSelfScopeCannotImpersonateAnotherApplicant() {
        UUID appUserId = UUID.randomUUID();
        UUID otherAppUserId = UUID.randomUUID();
        CurrentUser applicant = applicant(
                appUserId,
                Set.of("recruitment.application.read"),
                Set.of(ResolvedScope.of(ScopeType.SELF, otherAppUserId)));

        assertThat(RequiredScope.self(appUserId).isSatisfiedBy(applicant)).isTrue();
        assertThat(RequiredScope.self(otherAppUserId).isSatisfiedBy(applicant)).isFalse();
    }

    @Test
    void companyScopeDoesNotSatisfyApplicantSelfScopeWithSameId() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser applicant = applicant(
                UUID.randomUUID(),
                Set.of("recruitment.application.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, appUserId)));

        assertThat(RequiredScope.self(appUserId).isSatisfiedBy(applicant)).isFalse();
    }

    @Test
    void ceoAndSystemAdminCannotBypassAnotherApplicantsSelfBoundary() {
        RequiredScope otherApplicant = RequiredScope.self(UUID.randomUUID());
        CurrentUser ceo = applicant(
                UUID.randomUUID(),
                Set.of("ikal.ceo", "recruitment.application.read"),
                Set.of());
        CurrentUser systemAdmin = applicant(
                UUID.randomUUID(),
                Set.of("system.admin", "recruitment.application.read"),
                Set.of());

        assertThat(service().hasPermission(ceo, "recruitment.application.read", otherApplicant)).isFalse();
        assertThat(service().hasPermission(systemAdmin, "recruitment.application.read", otherApplicant)).isFalse();
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser applicant(
            UUID appUserId,
            Set<String> permissions,
            Set<ResolvedScope> scopes) {
        return new CurrentUser(appUserId, UUID.randomUUID(), "applicant-subject", permissions, scopes);
    }
}
