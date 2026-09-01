package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class AllSeedMigrationsReviewTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final Pattern INSERT_TARGET = Pattern.compile("(?i)\\bINSERT\\s+INTO\\s+([a-z][a-z0-9_]*)");
    private static final Set<String> FORBIDDEN_DATA_TARGETS =
            Set.of("app_users", "user_roles", "user_access_scopes", "customers", "employees", "orders");
    private static final List<String> SENSITIVE_MARKERS = List.of(
            "password_hash",
            "otp_hash",
            "access_token",
            "refresh_token",
            "private_key",
            "aws_access_key_id",
            "aws_secret_access_key");

    /** Explicit manifest: adding a seed requires a conscious table-level review here. */
    private static final Map<String, Set<String>> REVIEWED_SEEDS = reviewedSeeds();

    @Test
    void everySeedMigrationHasAnExplicitReviewedManifestEntry() throws IOException {
        assertThat(seedMigrations().stream().map(path -> path.getFileName().toString()).toList())
                .containsExactlyElementsOf(REVIEWED_SEEDS.keySet());
    }

    @Test
    void seedMigrationsOnlyWriteTheirReviewedCatalogOrBootstrapTables() throws IOException {
        for (Path migration : seedMigrations()) {
            String filename = migration.getFileName().toString();
            Set<String> actualTargets = insertTargets(executableSql(migration));

            assertThat(actualTargets)
                    .as("Seed table targets must be explicitly reviewed for %s", filename)
                    .containsExactlyInAnyOrderElementsOf(REVIEWED_SEEDS.get(filename));
            assertThat(actualTargets)
                    .as("Shared seeds must not create users, assignments, or operational records")
                    .doesNotContainAnyElementsOf(FORBIDDEN_DATA_TARGETS);
        }
    }

    @Test
    void allSeedsAreDeterministicNonDestructiveAndContainNoSensitiveValues() throws IOException {
        for (Path migration : seedMigrations()) {
            String sql = executableSql(migration).toLowerCase(Locale.ROOT);

            assertThat(sql)
                    .as("Seed %s must have deterministic conflict handling", migration.getFileName())
                    .contains("on conflict")
                    .doesNotContain("delete from")
                    .doesNotContain("truncate")
                    .doesNotContain("drop table")
                    .doesNotContain("drop column");

            for (String marker : SENSITIVE_MARKERS) {
                assertThat(sql)
                        .as("Seed %s must not contain sensitive marker %s", migration.getFileName(), marker)
                        .doesNotContain(marker);
            }
        }
    }

    @Test
    void reviewedOrganizationSeedsPreserveSkbCompanyAndBrandRules() throws IOException {
        String company = executableSql(MIGRATIONS.resolve("V24__seed_organization_ikal_company.sql"));
        String brands = executableSql(MIGRATIONS.resolve("V40__seed_organization_current_brands.sql"));

        assertThat(company)
                .contains("'00000000-0000-0000-0000-000000000001'")
                .contains("'Ikal'")
                .contains("'IKAL'")
                .contains("'SA'")
                .contains("'Asia/Riyadh'")
                .contains("'SAR'");
        assertThat(brands)
                .contains("'SH’Hala'", "'SHabab'", "'CheesyPal'", "'Luqma'")
                .contains("'SHHALA'", "'SHABAB'", "'CHEESYPAL'", "'LUQMA'")
                .contains("ON CONFLICT (brand_code) DO UPDATE SET")
                .doesNotContain("legal_entity_id = EXCLUDED.legal_entity_id")
                .doesNotContain("LasTapas", "Papel", "Tillit");
    }

    @Test
    void reviewedSecuritySeedsNeverAssignRealUsers() throws IOException {
        for (String filename : List.of(
                "V14__seed_security_default_permissions.sql",
                "V15__seed_security_default_roles.sql",
                "V16__seed_security_ceo_role.sql",
                "V17__seed_security_system_admin_role.sql")) {
            String sql = executableSql(MIGRATIONS.resolve(filename)).toLowerCase(Locale.ROOT);
            assertThat(sql)
                    .doesNotContain("insert into app_users")
                    .doesNotContain("insert into user_roles")
                    .doesNotContain("insert into user_access_scopes");
        }
    }

    private static Map<String, Set<String>> reviewedSeeds() {
        Map<String, Set<String>> seeds = new LinkedHashMap<>();
        seeds.put("V14__seed_security_default_permissions.sql", Set.of("permissions"));
        seeds.put(
                "V15__seed_security_default_roles.sql",
                Set.of("ikal_companies", "permissions", "roles", "role_permissions"));
        seeds.put(
                "V16__seed_security_ceo_role.sql",
                Set.of("ikal_companies", "permissions", "roles", "role_permissions"));
        seeds.put(
                "V17__seed_security_system_admin_role.sql",
                Set.of("ikal_companies", "permissions", "roles", "role_permissions"));
        seeds.put("V24__seed_organization_ikal_company.sql", Set.of("ikal_companies"));
        seeds.put("V40__seed_organization_current_brands.sql", Set.of("brands"));
        seeds.put("V41__seed_security_default_company_scope.sql", Set.of("access_scopes"));
        seeds.put("V42__seed_security_active_mvp_permissions.sql", Set.of("permissions"));
        seeds.put("V43__seed_security_default_ceo_role.sql", Set.of("roles", "role_permissions"));
        seeds.put("V44__seed_security_default_system_admin_role.sql", Set.of("roles", "role_permissions"));
        seeds.put("V46__seed_platform_public_sales_channels.sql", Set.of("sales_channels"));
        seeds.put("V47__seed_platform_optional_sales_channels.sql", Set.of("sales_channels"));
        seeds.put("V65__seed_security_event_resolution_permission.sql", Set.of("permissions", "role_permissions"));
        seeds.put("V89__seed_recruitment_application_read_permission.sql", Set.of("permissions", "role_permissions"));
        seeds.put("V90__seed_hr_employee_sensitive_read_permission.sql", Set.of("permissions", "role_permissions"));
        seeds.put("V91__seed_legal_entity_certificate_read_permission.sql", Set.of("permissions", "role_permissions"));
        seeds.put("V106__seed_customer_sensitive_read_permission.sql", Set.of("permissions"));
        seeds.put("V114__seed_restricted_raw_payload_read_permission.sql", Set.of("permissions"));
        seeds.put("V124__seed_order_status_notification_templates.sql", Set.of("notification_templates"));
        seeds.put("V125__seed_complaint_reply_notification_template.sql", Set.of("notification_templates"));
        seeds.put("V126__seed_job_application_status_notification_templates.sql", Set.of("notification_templates"));
        seeds.put("V134__seed_hr_request_read_permission.sql", Set.of("permissions"));
        seeds.put("V135__seed_hr_request_manage_permission.sql", Set.of("permissions"));
        seeds.put("V136__seed_hr_employee_sensitive_update_permission.sql", Set.of("permissions"));
        seeds.put("V138__seed_contact_message_read_permission.sql", Set.of("permissions", "role_permissions"));
        seeds.put("V144__seed_security_ceo_new_business_permissions.sql", Set.of("role_permissions"));
        seeds.put(
                "V206__seed_canonical_customer_management_permissions.sql",
                Set.of("permissions", "role_permissions"));
        seeds.put(
                "V207__seed_public_brand_menus.sql",
                Set.of("seed_public_menu_categories", "seed_public_menu_items", "menus",
                        "menu_categories", "menu_items"));
        seeds.put(
                "V260__seed_missing_knowledge_base_permission_aliases.sql",
                Set.of("permissions", "role_permissions"));
        return Collections.unmodifiableMap(seeds);
    }

    private static List<Path> seedMigrations() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATIONS)) {
            return files.filter(path -> path.getFileName().toString().matches("V\\d+__seed_.+\\.sql"))
                    .sorted((left, right) -> Integer.compare(version(left), version(right)))
                    .toList();
        }
    }

    private static int version(Path migration) {
        String filename = migration.getFileName().toString();
        return Integer.parseInt(filename.substring(1, filename.indexOf("__")));
    }

    private static Set<String> insertTargets(String sql) {
        Set<String> targets = new LinkedHashSet<>();
        Matcher matcher = INSERT_TARGET.matcher(sql);
        while (matcher.find()) {
            targets.add(matcher.group(1).toLowerCase(Locale.ROOT));
        }
        return targets;
    }

    private static String executableSql(Path migration) throws IOException {
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return sql.replaceAll("(?m)--.*$", " ");
    }
}
