package com.ikal.ops.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.integration.domain.*;
import com.ikal.ops.integration.dto.IntegrationManagementDtos.*;
import com.ikal.ops.integration.repository.*;
import com.ikal.ops.integration.service.IntegrationManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://127.0.0.1:5433/ikal_ops_dev}",
        "spring.datasource.username=${TEST_DB_USER:ikal}",
        "spring.datasource.password=${TEST_DB_PASSWORD:ikal_dev_password}",
        "spring.data.redis.host=${REDIS_HOST:127.0.0.1}",
        "spring.data.redis.port=${REDIS_PORT:6380}",
        "ikal.object-storage.enabled=true",
        "ikal.object-storage.endpoint=http://127.0.0.1:10000",
        "ikal.object-storage.internal-endpoint=http://127.0.0.1:10000",
        "ikal.object-storage.access-key=ikal_dev_minio",
        "ikal.object-storage.secret-key=ikal_dev_minio_password",
        "ikal.object-storage.bucket=ikal-dev",
        "ikal.object-storage.region=local"
})
@Transactional
class IntegrationManagementServiceIT {
    @Autowired IntegrationManagementService integrations;
    @Autowired IntegrationProviderRepository providers;
    @Autowired OutboxEventRepository outbox;
    @Autowired JdbcTemplate jdbc;

    @Test
    void accountCommandsAndRestrictedOutboxReconciliationUseDedicatedData() {
        UserScope scope = jdbc.query("""
                SELECT id, ikal_company_id FROM app_users
                WHERE deleted_at IS NULL ORDER BY created_at, id LIMIT 1
                """, rs -> {
            if (!rs.next()) throw new IllegalStateException("dev seed requires an app user");
            return new UserScope(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class));
        });
        CurrentUser actor = new CurrentUser(scope.userId(), scope.companyId(), "integration-it",
                Set.of("integration.manage"), companyScope(scope.companyId()));
        IntegrationProvider provider = providers.findAllByDeletedAtIsNullOrderByCodeAsc().stream()
                .filter(IntegrationProvider::isActive).findFirst()
                .orElseThrow(() -> new IllegalStateException("dev seed requires an active provider"));
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        CreateAccountRequest request = new CreateAccountRequest(provider.getId(), null, null,
                "it-" + suffix, "Integration IT " + suffix,
                "secret://integration-it/" + suffix, IntegrationAccountStatus.ACTIVE);
        String createKey = "it-account-" + suffix;
        AccountResponse created = integrations.createAccount(request, createKey, actor);
        AccountResponse replay = integrations.createAccount(request, createKey, actor);
        assertThat(replay.id()).isEqualTo(created.id());
        assertThat(created.credentialConfigured()).isTrue();
        assertThat(integrations.accounts(PaginationRequest.of(0, 100), actor).content())
                .extracting(AccountResponse::id).contains(created.id());

        OutboxEvent event = new OutboxEvent("IntegrationAccount", created.id(),
                "Integration.AccountChanged", "{\"private\":\"payload\"}");
        event.markCreated(actor.userId());
        outbox.saveAndFlush(event);
        OutboxDetailResponse restricted = integrations.outboxDetail(event.getId(), actor);
        assertThat(restricted.rawPayloadAvailable()).isTrue();
        assertThat(restricted.rawPayloadAuthorized()).isFalse();
        assertThat(restricted.payloadJson()).isNull();

        CurrentUser rawActor = new CurrentUser(scope.userId(), scope.companyId(), "integration-it-raw",
                Set.of("integration.manage", "integration.payload.raw.read"), companyScope(scope.companyId()));
        assertThat(integrations.outboxDetail(event.getId(), rawActor).payloadJson())
                .isEqualTo("{\"private\":\"payload\"}");
        integrations.deadLetterOutbox(event.getId(), new DeadLetterRequest("manual reconciliation"),
                "it-dead-" + suffix, actor);
        OutboxSummaryResponse retried = integrations.retryOutbox(event.getId(),
                "it-retry-" + suffix, actor);
        assertThat(retried.status()).isEqualTo(OutboxStatus.PENDING);
    }

    @Test
    void providerFaultDegradesHealthAndClearingItRecoversHealth() {
        UserScope scope = jdbc.query("""
                SELECT id, ikal_company_id FROM app_users
                WHERE deleted_at IS NULL ORDER BY created_at, id LIMIT 1
                """, rs -> {
            if (!rs.next()) throw new IllegalStateException("dev seed requires an app user");
            return new UserScope(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class));
        });
        CurrentUser reader = new CurrentUser(scope.userId(), scope.companyId(), "settings-health-it",
                Set.of("integration.read"), companyScope(scope.companyId()));
        jdbc.update("DELETE FROM dev_provider_faults WHERE ikal_company_id = ?", scope.companyId());
        List<ProviderHealthResponse> healthyBaseline = integrations.health(reader).providers();

        jdbc.update("""
                INSERT INTO dev_provider_faults
                  (id, ikal_company_id, provider, mode, reason, active, created_at, created_by, updated_at)
                VALUES (?, ?, 'all', 'FAIL', 'health test', TRUE, now(), ?, now())
                """, UUID.randomUUID(), scope.companyId(), scope.userId());
        assertThat(integrations.health(reader).status()).isEqualTo("DEGRADED");
        assertThat(integrations.health(reader).providers())
                .allMatch(provider -> provider.status().equals("DEGRADED")
                        || provider.status().equals("DISABLED"));

        jdbc.update("UPDATE dev_provider_faults SET active = FALSE WHERE ikal_company_id = ?",
                scope.companyId());
        assertThat(integrations.health(reader).providers())
                .extracting(ProviderHealthResponse::status)
                .containsExactlyElementsOf(healthyBaseline.stream()
                        .map(ProviderHealthResponse::status).toList());
    }

    private record UserScope(UUID userId, UUID companyId) { }

    private static Set<ResolvedScope> companyScope(UUID companyId) {
        return Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, companyId));
    }
}
