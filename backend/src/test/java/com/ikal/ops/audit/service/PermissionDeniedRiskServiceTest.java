package com.ikal.ops.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.audit.repository.AuditEventRepository;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import com.ikal.ops.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PermissionDeniedRiskServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T12:00:00Z");

    @Mock private AuditEventRepository auditEventRepository;
    @Mock private SecurityEventRepository securityEventRepository;
    @Mock private RequestContextProvider contextProvider;

    private PermissionDeniedRiskService service;
    private CurrentUser actor;

    @BeforeEach
    void setUp() {
        service = new PermissionDeniedRiskService(
                auditEventRepository, securityEventRepository, contextProvider,
                Clock.fixed(NOW, ZoneOffset.UTC));
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "actor", Set.of(), Set.of());
    }

    @Test
    void emitsMediumRiskEventAtRepeatedDenialThreshold() {
        when(auditEventRepository.countByActorUserIdAndActionAndCreatedAtGreaterThanEqual(
                actor.userId(), "security.permission.denied", NOW.minusSeconds(600))).thenReturn(5L);
        RequestContext context = RequestContext.forUser(
                UUID.randomUUID(), "en", "10.0.0.5", "Ikal Web", actor);
        when(contextProvider.current()).thenReturn(Optional.of(context));

        service.evaluate(actor);

        ArgumentCaptor<SecurityEvent> captor = ArgumentCaptor.forClass(SecurityEvent.class);
        verify(securityEventRepository).save(captor.capture());
        SecurityEvent event = captor.getValue();
        assertThat(event.getIkalCompanyId()).isEqualTo(actor.ikalCompanyId());
        assertThat(event.getActorUserId()).isEqualTo(actor.userId());
        assertThat(event.getEventType()).isEqualTo("security.permission_denied.pattern");
        assertThat(event.getRiskLevel()).isEqualTo("medium");
        assertThat(event.getIpAddress()).isEqualTo("10.0.0.5");
        assertThat(event.getUserAgent()).isEqualTo("Ikal Web");
        assertThat(event.getRequestId()).isEqualTo(context.requestId());
    }

    @Test
    void isolatedDenialsDoNotProduceSecurityEvent() {
        when(auditEventRepository.countByActorUserIdAndActionAndCreatedAtGreaterThanEqual(
                actor.userId(), "security.permission.denied", NOW.minusSeconds(600))).thenReturn(4L);

        service.evaluate(actor);

        verify(securityEventRepository, never()).save(any());
    }

    @Test
    void doesNotFloodEventsAfterThresholdWasAlreadyCrossed() {
        when(auditEventRepository.countByActorUserIdAndActionAndCreatedAtGreaterThanEqual(
                actor.userId(), "security.permission.denied", NOW.minusSeconds(600))).thenReturn(6L);

        service.evaluate(actor);

        verify(securityEventRepository, never()).save(any());
    }

    @Test
    void anonymousDenialCannotBeCorrelatedAndIsIgnored() {
        service.evaluate(null);

        verify(auditEventRepository, never())
                .countByActorUserIdAndActionAndCreatedAtGreaterThanEqual(any(), any(), any());
        verify(securityEventRepository, never()).save(any());
    }
}
