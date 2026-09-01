package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

class ProductionSeedDataControlTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final Path POLICY = Path.of("docs/database/SEED_DATA_STRATEGY.md");
    private static final Pattern INSERT_TARGET = Pattern.compile("(?i)\\bINSERT\\s+INTO\\s+([a-z][a-z0-9_]*)");
    private static final Set<String> APPROVED_PRODUCTION_TARGETS =
            Set.of("ikal_companies", "permissions", "roles", "role_permissions", "brands",
                    "access_scopes", "sales_channels", "notification_templates", "menus",
                    "menu_categories", "menu_items", "seed_public_menu_categories",
                    "seed_public_menu_items");
    private static final Set<String> APPROVED_PRODUCTION_SEEDS = Set.of(
            "V14__seed_security_default_permissions.sql",
            "V15__seed_security_default_roles.sql",
            "V16__seed_security_ceo_role.sql",
            "V17__seed_security_system_admin_role.sql",
            "V24__seed_organization_ikal_company.sql",
            "V40__seed_organization_current_brands.sql",
            "V41__seed_security_default_company_scope.sql",
            "V42__seed_security_active_mvp_permissions.sql",
            "V43__seed_security_default_ceo_role.sql",
            "V44__seed_security_default_system_admin_role.sql",
            "V46__seed_platform_public_sales_channels.sql",
            "V47__seed_platform_optional_sales_channels.sql",
            "V65__seed_security_event_resolution_permission.sql",
            "V89__seed_recruitment_application_read_permission.sql",
            "V90__seed_hr_employee_sensitive_read_permission.sql",
            "V91__seed_legal_entity_certificate_read_permission.sql",
            "V106__seed_customer_sensitive_read_permission.sql",
            "V114__seed_restricted_raw_payload_read_permission.sql",
            "V124__seed_order_status_notification_templates.sql",
            "V125__seed_complaint_reply_notification_template.sql",
            "V126__seed_job_application_status_notification_templates.sql",
            "V134__seed_hr_request_read_permission.sql",
            "V135__seed_hr_request_manage_permission.sql",
            "V136__seed_hr_employee_sensitive_update_permission.sql",
            "V138__seed_contact_message_read_permission.sql",
            "V144__seed_security_ceo_new_business_permissions.sql",
            "V206__seed_canonical_customer_management_permissions.sql",
            "V207__seed_public_brand_menus.sql",
            "V260__seed_missing_knowledge_base_permission_aliases.sql");

    @Test
    void productionLoadsOnlyTheReviewedSharedMigrationLocation() {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource("application-production.yml"));
        java.util.Properties properties = factory.getObject();

        assertThat(properties).isNotNull();
        assertThat(properties)
                .containsEntry("spring.config.activate.on-profile", "production")
                .containsEntry("spring.flyway.enabled", true)
                .containsEntry("spring.flyway.locations", "classpath:db/migration");
        assertThat(properties.getProperty("spring.flyway.locations"))
                .doesNotContain("local", "dev", "demo", "sample", "fake");
    }

    @Test
    void everyProductionSeedIsExplicitlyApprovedAndWritesOnlyControlledTargets() throws IOException {
        List<Path> seeds = seedMigrations();
        assertThat(seeds.stream().map(path -> path.getFileName().toString()))
                .containsExactlyInAnyOrderElementsOf(APPROVED_PRODUCTION_SEEDS);

        for (Path seed : seeds) {
            String sql = executableSql(seed);
            Matcher inserts = INSERT_TARGET.matcher(sql);
            while (inserts.find()) {
                assertThat(inserts.group(1).toLowerCase(Locale.ROOT))
                        .as("Unapproved production seed target in %s", seed.getFileName())
                        .isIn(APPROVED_PRODUCTION_TARGETS);
            }

            assertThat(sql.toLowerCase(Locale.ROOT))
                    .doesNotContain("insert into app_users")
                    .doesNotContain("insert into user_roles")
                    .doesNotContain("insert into user_access_scopes")
                    .doesNotContain("delete from")
                    .doesNotContain("truncate");
        }
    }

    @Test
    void productionSeedPolicyRequiresMinimalControlledForwardOnlyChanges() throws IOException {
        assertThat(Files.readString(POLICY, StandardCharsets.UTF_8))
                .contains("### Production controls")
                .contains("Approved production seed targets")
                .contains("new forward-only Flyway migration")
                .contains("must never create user accounts")
                .contains("never production seed data");
    }

    private static List<Path> seedMigrations() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATIONS)) {
            return files.filter(path -> path.getFileName().toString().matches("V\\d+__seed_.+\\.sql"))
                    .toList();
        }
    }

    private static String executableSql(Path migration) throws IOException {
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return sql.replaceAll("(?m)--.*$", " ");
    }
}
