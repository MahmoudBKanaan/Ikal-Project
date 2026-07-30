package com.ikal.ops.audit.service;

import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.audit.repository.AuditEventRepository;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import com.ikal.ops.security.CurrentUser;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Raises a security event when one actor repeatedly probes permissions in a short window. */
@Service
public class PermissionDeniedRiskService {
    static final int SUSPICIOUS_DENIAL_THRESHOLD = 5;
    static final Duration SUSPICIOUS_DENIAL_WINDOW = Duration.ofMinutes(10);

    private final AuditEventRepository auditEventRepository;
    private final SecurityEventRepository securityEventRepository;
    private final RequestContextProvider contextProvider;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public PermissionDeniedRiskService(
            AuditEventRepository auditEventRepository,
            SecurityEventRepository securityEventRepository,
            RequestContextProvider contextProvider) {
        this(auditEventRepository, securityEventRepository, contextProvider, Clock.systemUTC());
    }

    PermissionDeniedRiskService(
            AuditEventRepository auditEventRepository,
            SecurityEventRepository securityEventRepository,
            RequestContextProvider contextProvider,
            Clock clock) {
        this.auditEventRepository = Objects.requireNonNull(auditEventRepository);
        this.securityEventRepository = Objects.requireNonNull(securityEventRepository);
        this.contextProvider = Objects.requireNonNull(contextProvider);
        this.clock = Objects.requireNonNull(clock);
    }

    @Transactional
    public void evaluate(CurrentUser actor) {
        if (actor == null) return;
        Instant windowStart = clock.instant().minus(SUSPICIOUS_DENIAL_WINDOW);
        long denialCount = auditEventRepository.countByActorUserIdAndActionAndCreatedAtGreaterThanEqual(
                actor.userId(), "security.permission.denied", windowStart);
        if (denialCount != SUSPICIOUS_DENIAL_THRESHOLD) return;

        SecurityEvent event = new SecurityEvent(
                actor.ikalCompanyId(), actor.userId(), "security.permission_denied.pattern", "medium");
        contextProvider.current().ifPresent(context -> attachRequest(event, context));
        securityEventRepository.save(event);
    }

    private static void attachRequest(SecurityEvent event, RequestContext context) {
        event.attachRequest(context.ipAddress(), context.userAgent(), context.requestId());
    }
}
