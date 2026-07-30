package com.ikal.ops.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.common.event.ApiAbuseDetectedEvent;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@Tag("unit")
class ApiAbuseSecurityEventListenerTest {
    @Test
    void persistsSafeAnonymousRateLimitEventWithRequestContext() {
        SecurityEventRepository repository = mock(SecurityEventRepository.class);
        RequestContextProvider contexts = mock(RequestContextProvider.class);
        UUID companyId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        when(contexts.current()).thenReturn(Optional.of(
                RequestContext.anonymous(requestId, "en", "203.0.113.10", "safe-agent")));
        ApiAbuseSecurityEventListener listener =
                new ApiAbuseSecurityEventListener(repository, contexts, companyId);

        listener.onApiAbuse(new ApiAbuseDetectedEvent(ApiAbuseDetectedEvent.Type.RATE_LIMIT_EXCEEDED));

        ArgumentCaptor<SecurityEvent> captured = ArgumentCaptor.forClass(SecurityEvent.class);
        verify(repository).save(captured.capture());
        SecurityEvent event = captured.getValue();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isNull();
        assertThat(event.getEventType()).isEqualTo("api.abuse.rate_limit_exceeded");
        assertThat(event.getRiskLevel()).isEqualTo("medium");
        assertThat(event.getIpAddress()).isEqualTo("203.0.113.10");
        assertThat(event.getRequestId()).isEqualTo(requestId);
        assertThat(event.toString()).doesNotContain("token", "password", "bucket");
    }

    @Test
    void usesDefaultCompanyWhenRequestContextIsUnavailable() {
        SecurityEventRepository repository = mock(SecurityEventRepository.class);
        RequestContextProvider contexts = mock(RequestContextProvider.class);
        when(contexts.current()).thenReturn(Optional.empty());
        UUID defaultCompanyId = UUID.randomUUID();
        ApiAbuseSecurityEventListener listener =
                new ApiAbuseSecurityEventListener(repository, contexts, defaultCompanyId);

        listener.onApiAbuse(new ApiAbuseDetectedEvent(ApiAbuseDetectedEvent.Type.CAPTCHA_REJECTED));

        ArgumentCaptor<SecurityEvent> captured = ArgumentCaptor.forClass(SecurityEvent.class);
        verify(repository).save(captured.capture());
        assertThat(captured.getValue().getIkalCompanyId()).isEqualTo(defaultCompanyId);
        assertThat(captured.getValue().getEventType()).isEqualTo("api.abuse.captcha_rejected");
    }
}
