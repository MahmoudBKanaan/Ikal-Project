package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.repository.AppUserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoginFailureRiskServiceTest {
    @Mock private AppUserRepository userRepository;
    @Mock private SecurityEventRepository securityEventRepository;
    @Mock private AppUser user;

    @Test
    void persistsFailureWithoutEscalationBelowThreshold() {
        Instant now = Instant.parse("2026-07-13T21:00:00Z");
        when(user.recordFailedLogin(now, 5, Duration.ofMinutes(30))).thenReturn(false);
        LoginFailureRiskService service = new LoginFailureRiskService(
                userRepository, securityEventRepository, 5, Duration.ofMinutes(30));

        assertThat(service.recordFailure(user, now)).isFalse();
        verify(userRepository).save(user);
        verify(securityEventRepository, never()).save(any());
    }

    @Test
    void raisesHighRiskSecurityEventWhenThresholdLocksAccount() {
        Instant now = Instant.parse("2026-07-13T21:00:00Z");
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(user.recordFailedLogin(now, 5, Duration.ofMinutes(30))).thenReturn(true);
        when(user.getId()).thenReturn(userId);
        when(user.getIkalCompanyId()).thenReturn(companyId);
        LoginFailureRiskService service = new LoginFailureRiskService(
                userRepository, securityEventRepository, 5, Duration.ofMinutes(30));

        assertThat(service.recordFailure(user, now)).isTrue();
        ArgumentCaptor<SecurityEvent> event = ArgumentCaptor.forClass(SecurityEvent.class);
        verify(securityEventRepository).save(event.capture());
        assertThat(event.getValue().getActorUserId()).isEqualTo(userId);
        assertThat(event.getValue().getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getValue().getEventType()).isEqualTo("auth.login.account_locked");
        assertThat(event.getValue().getRiskLevel()).isEqualTo("high");
    }
}
