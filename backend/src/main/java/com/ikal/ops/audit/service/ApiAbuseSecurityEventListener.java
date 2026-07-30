package com.ikal.ops.audit.service;

import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.common.event.ApiAbuseDetectedEvent;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persists API abuse signals through the established append-oriented security event store. */
@Service
public class ApiAbuseSecurityEventListener {
    private final SecurityEventRepository repository;
    private final RequestContextProvider contextProvider;
    private final UUID defaultCompanyId;

    public ApiAbuseSecurityEventListener(
            SecurityEventRepository repository,
            RequestContextProvider contextProvider,
            @Value("${ikal.security.default-company-id:00000000-0000-0000-0000-000000000001}") UUID defaultCompanyId) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.contextProvider = Objects.requireNonNull(contextProvider, "contextProvider is required");
        this.defaultCompanyId = Objects.requireNonNull(defaultCompanyId, "defaultCompanyId is required");
    }

    @EventListener
    @Transactional
    public void onApiAbuse(ApiAbuseDetectedEvent signal) {
        RequestContext context = contextProvider.current().orElse(null);
        UUID companyId = context != null && context.ikalCompanyId() != null
                ? context.ikalCompanyId() : defaultCompanyId;
        UUID actorId = context != null && context.currentUser() != null
                ? context.currentUser().userId() : null;
        SecurityEvent event = new SecurityEvent(
                companyId, actorId, signal.type().eventType(), signal.type().riskLevel());
        if (context != null) {
            event.attachRequest(context.ipAddress(), context.userAgent(), context.requestId());
        }
        repository.save(event);
    }
}
