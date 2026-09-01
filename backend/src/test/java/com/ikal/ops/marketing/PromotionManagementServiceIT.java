package com.ikal.ops.marketing;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.marketing.dto.PromotionDtos.CampaignResponse;
import com.ikal.ops.marketing.dto.PromotionDtos.CampaignWriteRequest;
import com.ikal.ops.marketing.service.PromotionManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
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
        "ikal.object-storage.access-key=ikal-dev",
        "ikal.object-storage.secret-key=ikal-dev-secret",
        "ikal.object-storage.bucket=ikal-dev",
        "ikal.object-storage.region=local"
})
@Transactional
class PromotionManagementServiceIT {
    @Autowired PromotionManagementService promotions;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;

    @Test
    void createsAndReadsBackCampaignAgainstMigratedPostgresSchema() {
        UserScope scope = jdbc.query("""
                SELECT u.id, u.ikal_company_id, b.id
                FROM app_users u
                JOIN brands b ON b.ikal_company_id = u.ikal_company_id
                WHERE u.deleted_at IS NULL AND b.deleted_at IS NULL
                ORDER BY u.created_at, b.created_at
                LIMIT 1
                """, rs -> {
            if (!rs.next()) throw new IllegalStateException("dev seed requires a user and brand");
            return new UserScope(
                    rs.getObject(1, UUID.class),
                    rs.getObject(2, UUID.class),
                    rs.getObject(3, UUID.class));
        });
        CurrentUser actor = new CurrentUser(
                scope.userId(), scope.companyId(), "promotion-it",
                Set.of("promotion.manage"),
                Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, scope.companyId())));
        String code = "IT_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        CampaignWriteRequest request = new CampaignWriteRequest(
                scope.brandId(), null, code,
                "Campaign integration test", "اختبار تكامل الحملة",
                "Campaign integration test description", "وصف اختبار تكامل الحملة",
                "ORDER_DISCOUNT", "PERCENTAGE", new BigDecimal("10.0000"),
                BigDecimal.ZERO, 10, false, true, List.of(),
                "ALL_CUSTOMERS", null, json.createObjectNode(), json.createObjectNode(),
                Instant.now().plusSeconds(60), null, null, null, null);

        CampaignResponse created = promotions.create(request, actor);

        assertThat(created.id()).isNotNull();
        assertThat(created.code()).isEqualTo(code);
        assertThat(created.status()).isEqualTo("DRAFT");
        assertThat(created.version()).isZero();
        assertThat(created.menuItems()).isEmpty();
    }

    private record UserScope(UUID userId, UUID companyId, UUID brandId) {}
}
