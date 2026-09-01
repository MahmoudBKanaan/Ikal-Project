package com.ikal.ops.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.repository.AppUserRepository;
import jakarta.persistence.LockModeType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class SecurityEventResolutionServiceTest {

    @Mock private SecurityEventRepository repository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private AppUserRepository userRepository;

    @Test
    void resolvesCompanyEventAndWritesResolverAuditRecord() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        CurrentUser user = user(userId, companyId);
        SecurityEvent event = event(companyId, eventId);
        event.attachDetails("{\"accessToken\":\"raw-token\",\"attemptCount\":5}");
        when(repository.findByIdAndIkalCompanyId(eventId, companyId)).thenReturn(Optional.of(event));
        when(repository.save(event)).thenReturn(event);
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(
                new AppUser(companyId, "analyst@ikal.test", "Security Analyst")));

        var response = service().resolve(eventId, "Reviewed and contained", user);

        verify(permissionService).require(
                user,
                SecurityEventResolutionService.RESOLVE_PERMISSION,
                RequiredScope.ikalCompany(companyId));
        verify(repository).save(event);
        assertThat(response.id()).isEqualTo(eventId);
        assertThat(response.resolvedBy()).isEqualTo(userId);
        assertThat(response.resolvedAt()).isNotNull();
        assertThat(response.resolutionReason()).isEqualTo("Reviewed and contained");
        assertThat(response.resolverDisplayName()).isEqualTo("Security Analyst");
        assertThat(response.resolverEmail()).isEqualTo("analyst@ikal.test");
        assertThat(response.detailsJson())
                .contains("\"accessToken\":\"[REDACTED]\"")
                .doesNotContain("raw-token");

        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(audit.capture());
        assertThat(audit.getValue().ikalCompanyId()).isEqualTo(companyId);
        assertThat(audit.getValue().actorUserId()).isEqualTo(userId);
        assertThat(audit.getValue().action()).isEqualTo("security.event.resolved");
        assertThat(audit.getValue().resourceType()).isEqualTo("SECURITY_EVENT");
        assertThat(audit.getValue().resourceId()).isEqualTo(eventId);
        assertThat(audit.getValue().detailsJson()).contains(eventId.toString());
    }

    @Test
    void hidesEventsOutsideAuthenticatedCompany() {
        UUID companyId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), companyId);
        when(repository.findByIdAndIkalCompanyId(eventId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().resolve(eventId, "Not applicable", user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Security event not found");

        verify(repository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void rejectsResolverWithoutPermissionBeforeLoadingOrMutatingEvent() {
        UUID companyId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), companyId, "subject", Set.of(), Set.of());
        RequiredScope companyScope = RequiredScope.ikalCompany(companyId);
        doThrow(new AccessDeniedException("Missing permission: "
                        + SecurityEventResolutionService.RESOLVE_PERMISSION))
                .when(permissionService)
                .require(user, SecurityEventResolutionService.RESOLVE_PERMISSION, companyScope);

        assertThatThrownBy(() -> service().resolve(eventId, "Reviewed", user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining(SecurityEventResolutionService.RESOLVE_PERMISSION);

        verify(repository, never()).findByIdAndIkalCompanyId(any(), any());
        verify(repository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void rejectsAlreadyResolvedEventWithoutWritingAnotherAuditRecord() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), companyId);
        SecurityEvent event = event(companyId, eventId);
        event.markResolved(UUID.randomUUID(), "Previously reviewed");
        when(repository.findByIdAndIkalCompanyId(eventId, companyId)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service().resolve(eventId, "Reviewed again", user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Security event is already resolved");

        verify(repository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void repositoryResolutionLookupUsesPessimisticWriteLock() throws Exception {
        Method lookup = SecurityEventRepository.class.getMethod(
                "findByIdAndIkalCompanyId", UUID.class, UUID.class);

        assertThat(lookup.getAnnotation(Lock.class).value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    private SecurityEventResolutionService service() {
        return new SecurityEventResolutionService(
                repository, permissionService, auditService, userRepository);
    }

    private static CurrentUser user(UUID userId, UUID companyId) {
        return new CurrentUser(
                userId,
                companyId,
                "subject",
                Set.of(SecurityEventResolutionService.RESOLVE_PERMISSION),
                Set.of());
    }

    private static SecurityEvent event(UUID companyId, UUID eventId) throws Exception {
        SecurityEvent event = new SecurityEvent(companyId, null, "auth.login.failed", "high");
        set(event, "id", eventId);
        set(event, "createdAt", Instant.parse("2026-07-13T10:00:00Z"));
        return event;
    }

    private static void set(SecurityEvent event, String fieldName, Object value) throws Exception {
        Field field = SecurityEvent.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(event, value);
    }
}
