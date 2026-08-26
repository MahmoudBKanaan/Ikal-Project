package com.ikal.ops.audit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.audit.domain.AuditEvent;
import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.support.BaseIntegrationTest;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackageClasses = AuditEvent.class)
@EnableJpaRepositories(basePackageClasses = AuditEventRepository.class)
@ContextConfiguration(classes = AuditRepositoryTest.TestApplication.class)
class AuditRepositoryTest extends BaseIntegrationTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final AuditEventRepository auditEventRepository;
    private final SecurityEventRepository securityEventRepository;
    private final TestEntityManager entityManager;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    AuditRepositoryTest(
            AuditEventRepository auditEventRepository,
            SecurityEventRepository securityEventRepository,
            TestEntityManager entityManager,
            JdbcTemplate jdbcTemplate) {
        this.auditEventRepository = auditEventRepository;
        this.securityEventRepository = securityEventRepository;
        this.entityManager = entityManager;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    void auditEventRepositoryPersistsAndFindsAppendOnlyEventsByScopeAndRequest() {
        UUID companyId = insertCompany("AUD-REPO-A");
        UUID otherCompanyId = insertCompany("AUD-REPO-B");
        UUID brandId = insertBrand(companyId);
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        UUID actorUserId = insertUser(companyId);
        UUID requestId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        AuditEvent event = new AuditEvent(
                companyId,
                legalEntityId,
                actorUserId,
                "audit.export",
                "report",
                resourceId);
        event.attachRequest("10.0.0.1", "Ikal Web/1.0", requestId);
        event.attachDetails("{\"format\":\"csv\",\"accessToken\":\"raw-access-token\"}");

        AuditEvent saved = auditEventRepository.save(event);
        entityManager.flush();
        entityManager.clear();

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getCorrelationId()).isEqualTo(requestId.toString());
        assertThat(saved.getDetailsJson())
                .contains("\"accessToken\":\"[REDACTED]\"")
                .doesNotContain("raw-access-token");
        assertThat(auditEventRepository.findTop50ByIkalCompanyIdOrderByCreatedAtDesc(companyId))
                .extracting(AuditEvent::getId)
                .containsExactly(saved.getId());
        assertThat(auditEventRepository.findTop50ByIkalCompanyIdOrderByCreatedAtDesc(otherCompanyId)).isEmpty();
        assertThat(auditEventRepository.findTop50ByLegalEntityIdOrderByCreatedAtDesc(legalEntityId))
                .extracting(AuditEvent::getId)
                .containsExactly(saved.getId());
        assertThat(auditEventRepository.findByRequestId(requestId))
                .extracting(AuditEvent::getId)
                .containsExactly(saved.getId());
    }

    @Test
    void securityEventRepositoryPersistsFindsAndResolvesSecurityEvents() {
        UUID companyId = insertCompany("AUD-REPO-C");
        UUID otherCompanyId = insertCompany("AUD-REPO-D");
        UUID actorUserId = insertUser(companyId);
        UUID requestId = UUID.randomUUID();
        SecurityEvent event = new SecurityEvent(companyId, actorUserId, "auth.login.failed", "high");
        event.attachRequest("10.0.0.2", "Ikal Admin/1.0", requestId);
        event.attachDetails("{\"otpValue\":\"654321\",\"attemptCount\":5}");

        SecurityEvent saved = securityEventRepository.save(event);
        entityManager.flush();
        entityManager.clear();

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getDetailsJson())
                .contains("\"otpValue\":\"[REDACTED]\"")
                .contains("\"attemptCount\":5")
                .doesNotContain("654321");
        assertThat(securityEventRepository.findTop50ByIkalCompanyIdOrderByCreatedAtDesc(companyId))
                .extracting(SecurityEvent::getId)
                .containsExactly(saved.getId());
        assertThat(securityEventRepository.findTop50ByIkalCompanyIdOrderByCreatedAtDesc(otherCompanyId)).isEmpty();
        assertThat(securityEventRepository.findByRequestId(requestId))
                .extracting(SecurityEvent::getId)
                .containsExactly(saved.getId());
        assertThat(securityEventRepository.findByIkalCompanyIdAndResolvedAtIsNullOrderByCreatedAtDesc(companyId))
                .extracting(SecurityEvent::getId)
                .containsExactly(saved.getId());

        SecurityEvent unresolved = securityEventRepository.findById(saved.getId()).orElseThrow();
        unresolved.markResolved(actorUserId, "Reviewed in repository test");
        entityManager.flush();
        entityManager.clear();

        assertThat(securityEventRepository.findByIkalCompanyIdAndResolvedAtIsNullOrderByCreatedAtDesc(companyId))
                .isEmpty();
        assertThat(securityEventRepository.findById(saved.getId()))
                .get()
                .satisfies(resolved -> {
                    assertThat(resolved.getResolvedBy()).isEqualTo(actorUserId);
                    assertThat(resolved.getResolvedAt()).isNotNull();
                });
    }

    @Test
    void auditServicePersistsKnowledgeBaseRequiredAuditActionsWithRequestContext() throws Exception {
        UUID companyId = insertCompany("AUD-REPO-E");
        UUID brandId = insertBrand(companyId);
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        UUID actorUserId = insertUser(companyId);
        UUID requestId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        UUID accessScopeId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID sensitiveReadId = UUID.randomUUID();
        UUID sensitiveWriteId = UUID.randomUUID();
        UUID exportId = UUID.randomUUID();
        UUID integrationResourceId = UUID.randomUUID();
        CurrentUser currentUser = new CurrentUser(
                actorUserId,
                companyId,
                "oidc|" + actorUserId,
                Set.of("audit.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, legalEntityId)));
        RequestContext context = RequestContext
                .forUser(requestId, "en", " 10.0.0.10 ", " Ikal Audit Test/1.0 ", currentUser)
                .withLegalEntity(legalEntityId);
        AuditService service = new AuditService(
                auditEventRepository,
                new StaticRequestContextProvider(context),
                org.mockito.Mockito.mock(com.ikal.ops.audit.service.PermissionDeniedRiskService.class));

        service.recordPermissionDenied(currentUser, "payroll.salary.update", RequiredScope.legalEntity(legalEntityId));
        service.recordRoleChange(targetUserId, roleId, "user.role.assigned");
        service.recordScopeChange(targetUserId, accessScopeId, "user.scope.assigned");
        service.recordSensitiveRead("employee_sensitive_profile", sensitiveReadId);
        service.recordSensitiveWrite("payroll_run", sensitiveWriteId);
        service.recordExport("crm_customer_export", exportId);
        service.recordIntegrationAction("zatca", integrationResourceId, "submit_invoice");

        entityManager.flush();
        entityManager.clear();

        var persistedEvents = auditEventRepository.findByRequestId(requestId);
        assertThat(persistedEvents)
                .hasSize(7)
                .allSatisfy(event -> {
                    assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
                    assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
                    assertThat(event.getActorUserId()).isEqualTo(actorUserId);
                    assertThat(event.getIpAddress()).isEqualTo("10.0.0.10");
                    assertThat(event.getUserAgent()).isEqualTo("Ikal Audit Test/1.0");
                });
        assertThat(persistedEvents)
                .extracting(AuditEvent::getAction)
                .containsExactlyInAnyOrder(
                        "security.permission.denied",
                        "security.role.changed",
                        "security.scope.changed",
                        "audit.sensitive.read",
                        "audit.sensitive.write",
                        "audit.export",
                        "audit.integration.action");
        assertThat(eventByAction(persistedEvents, "audit.sensitive.read").getResourceId()).isEqualTo(sensitiveReadId);
        assertThat(eventByAction(persistedEvents, "audit.sensitive.write").getResourceId()).isEqualTo(sensitiveWriteId);
        assertThat(eventByAction(persistedEvents, "audit.export").getResourceId()).isEqualTo(exportId);

        assertThat(assertDetails(eventByAction(persistedEvents, "security.permission.denied")))
                .containsEntry("permissionCode", "payroll.salary.update")
                .containsEntry("scopeType", "LEGAL_ENTITY")
                .containsEntry("scopeId", legalEntityId.toString());
        assertThat(assertDetails(eventByAction(persistedEvents, "security.role.changed")))
                .containsEntry("changeType", "user.role.assigned")
                .containsEntry("roleId", roleId.toString())
                .containsEntry("targetUserId", targetUserId.toString());
        assertThat(assertDetails(eventByAction(persistedEvents, "security.scope.changed")))
                .containsEntry("changeType", "user.scope.assigned")
                .containsEntry("accessScopeId", accessScopeId.toString())
                .containsEntry("targetUserId", targetUserId.toString());
        assertThat(assertDetails(eventByAction(persistedEvents, "audit.integration.action")))
                .containsEntry("integrationName", "zatca")
                .containsEntry("integrationAction", "submit_invoice");
    }

    private UUID insertCompany(String codePrefix) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO ikal_companies (
                    name_en, name_ar, code, country_code, timezone, default_currency, status
                )
                VALUES (?, ?, ?, 'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """,
                UUID.class,
                codePrefix + " Company",
                codePrefix + " Company AR",
                codePrefix + "-" + UUID.randomUUID());
    }

    private UUID insertBrand(UUID companyId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO brands (
                    ikal_company_id, name_en, name_ar, brand_code, brand_type, status
                )
                VALUES (?, ?, ?, ?, 'RESTAURANT', 'ACTIVE')
                RETURNING id
                """,
                UUID.class,
                companyId,
                "Audit Repository Brand",
                "Audit Repository Brand AR",
                "AUD-BRAND-" + UUID.randomUUID());
    }

    private UUID insertLegalEntity(UUID companyId, UUID brandId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO legal_entities (
                    ikal_company_id,
                    brand_id,
                    legal_name_en,
                    legal_name_ar,
                    commercial_registration_number,
                    country_code,
                    status
                )
                VALUES (?, ?, ?, ?, ?, 'SA', 'ACTIVE')
                RETURNING id
                """,
                UUID.class,
                companyId,
                brandId,
                "Audit Repository Legal Entity",
                "Audit Repository Legal Entity AR",
                "CR-" + UUID.randomUUID());
    }

    private UUID insertUser(UUID companyId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO app_users (
                    ikal_company_id, email, display_name, user_type, status
                )
                VALUES (?, ?, ?, 'INTERNAL', 'ACTIVE')
                RETURNING id
                """,
                UUID.class,
                companyId,
                "audit-repository@example.com",
                "Audit Repository User");
    }

    private static AuditEvent eventByAction(Iterable<AuditEvent> events, String action) {
        return assertThat(events)
                .filteredOn(event -> action.equals(event.getAction()))
                .singleElement()
                .actual();
    }

    private static Map<String, String> assertDetails(AuditEvent event) throws Exception {
        assertThat(event.getDetailsJson()).isNotBlank();
        return OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
    }

    private static final class StaticRequestContextProvider extends RequestContextProvider {

        private final RequestContext context;

        private StaticRequestContextProvider(RequestContext context) {
            this.context = context;
        }

        @Override
        public Optional<RequestContext> current() {
            return Optional.of(context);
        }
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
