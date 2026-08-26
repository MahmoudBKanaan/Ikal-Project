package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SeedDataStrategyArchitectureTest {

    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");
    private static final Pattern SEED_MIGRATION_NAME =
            Pattern.compile("V\\d+__seed_[a-z0-9]+(_[a-z0-9]+)*\\.sql");
    private static final List<String> SECRET_MARKERS = List.of(
            "password",
            "secret",
            "access_token",
            "refresh_token",
            "private_key",
            "aws_access_key_id",
            "aws_secret_access_key");
    private static final Set<String> REVIEWED_CATALOG_LOADS =
            Set.of("V167__load_saudi_location_catalogue.sql");

    @Test
    void seedMigrationsUseDedicatedFlywayNamingConvention() throws IOException {
        for (Path migration : seedMigrations()) {
            assertThat(migration.getFileName().toString())
                    .as("Seed migrations must use V<n>__seed_<area>_<purpose>.sql: %s", migration)
                    .matches(SEED_MIGRATION_NAME);
        }
    }

    @Test
    void seedMigrationsDoNotContainRealSecretMarkers() throws IOException {
        for (Path migration : seedMigrations()) {
            String sql = Files.readString(migration).toLowerCase(Locale.ROOT);

            for (String marker : SECRET_MARKERS) {
                assertThat(sql)
                        .as("Seed migrations must not contain secret marker '%s': %s", marker, migration)
                        .doesNotContain(marker);
            }
        }
    }

    @Test
    void nonSeedMigrationsDoNotInsertBusinessSeedData() throws IOException {
        for (Path migration : allMigrations()) {
            if (migration.getFileName().toString().contains("__seed_")) {
                continue;
            }
            if (REVIEWED_CATALOG_LOADS.contains(migration.getFileName().toString())) {
                continue;
            }
            String sql = Files.readString(migration).toLowerCase(Locale.ROOT);

            // Data-preserving schema migrations may backfill a newly introduced table/column
            // from existing tenant data. They are not reference/business seed migrations.
            if (sql.contains("insert into") && sql.contains("select")) {
                continue;
            }

            assertThat(sql)
                    .as("Non-seed migrations should create schema only: %s", migration)
                    .doesNotContain("insert into");
        }
    }

    @Test
    void migrationsNeverInsertObsoleteBrandsAsCurrentSeedData() throws IOException {
        for (Path migration : allMigrations()) {
            String executableSql = executableSql(migration).toLowerCase(Locale.ROOT);
            if (!executableSql.contains("insert into brands")) {
                continue;
            }

            assertThat(executableSql)
                    .as("SKB v3 forbids obsolete current-brand seeds in %s", migration.getFileName())
                    .doesNotContain("lastapas")
                    .doesNotContain("las tapas")
                    .doesNotContain("papel")
                    .doesNotContain("tillit");
        }
    }

    @Test
    void currentBrandSeedContainsActiveLuqmaRecord() throws IOException {
        Path currentBrands = MIGRATION_DIR.resolve("V40__seed_organization_current_brands.sql");
        String sql = executableSql(currentBrands).toLowerCase(Locale.ROOT);

        assertThat(currentBrands).exists().isRegularFile();
        assertThat(sql)
                .contains("insert into brands")
                .contains("'luqma'")
                .contains("'لقمة'")
                .contains("'active'")
                .contains("on conflict (brand_code) do update set")
                .doesNotContain("lastapas")
                .doesNotContain("papel")
                .doesNotContain("tillit");
    }

    @Test
    void defaultPermissionSeedUsesIdempotentReferenceDataPattern() throws IOException {
        Path permissionSeed = MIGRATION_DIR.resolve("V14__seed_security_default_permissions.sql");
        String sql = Files.readString(permissionSeed).toLowerCase(Locale.ROOT);

        assertThat(permissionSeed).exists().isRegularFile();
        assertThat(sql)
                .contains("insert into permissions")
                .contains("on conflict (code) do update set")
                .contains("security.user.manage")
                .contains("security.role.manage")
                .contains("security.scope.manage")
                .contains("orders.order.read")
                .contains("payroll.run.approve");
    }

    @Test
    void defaultRoleSeedUsesScopedCatalogRolesAndDoesNotAssignUsers() throws IOException {
        Path roleSeed = MIGRATION_DIR.resolve("V15__seed_security_default_roles.sql");
        String sql = Files.readString(roleSeed).toLowerCase(Locale.ROOT);

        assertThat(roleSeed).exists().isRegularFile();
        assertThat(sql)
                .contains("insert into ikal_companies")
                .contains("insert into permissions")
                .contains("insert into roles")
                .contains("on conflict (ikal_company_id, code) do update set")
                .contains("'ceo'")
                .contains("'system.admin'")
                .contains("insert into role_permissions")
                .doesNotContain("insert into user_roles");
    }

    @Test
    void ikalCompanySeedUsesStableCompanyCodeAndIdempotentFlywayPattern() throws IOException {
        Path companySeed = MIGRATION_DIR.resolve("V24__seed_organization_ikal_company.sql");
        String sql = Files.readString(companySeed).toLowerCase(Locale.ROOT);

        assertThat(companySeed).exists().isRegularFile();
        assertThat(sql)
                .contains("insert into ikal_companies")
                .contains("'00000000-0000-0000-0000-000000000001'")
                .contains("'ikal'")
                .contains("'sa'")
                .contains("'asia/riyadh'")
                .contains("'sar'")
                .contains("'active'")
                .contains("on conflict (code) do update set")
                .contains("updated_at = now()")
                .doesNotContain("insert into app_users")
                .doesNotContain("insert into user_roles");
    }

    @Test
    void ceoRoleSeedGrantsBusinessPermissionsWithoutTechnicalAdministration() throws IOException {
        Path ceoRoleSeed = MIGRATION_DIR.resolve("V16__seed_security_ceo_role.sql");
        String sql = Files.readString(ceoRoleSeed).toLowerCase(Locale.ROOT);

        assertThat(ceoRoleSeed).exists().isRegularFile();
        assertThat(sql)
                .contains("insert into roles")
                .contains("'ceo'")
                .contains("insert into role_permissions")
                .contains("permission.domain not in ('audit', 'security', 'system')")
                .contains("permission.code <> 'system.admin'")
                .doesNotContain("insert into user_roles");
    }

    @Test
    void systemAdminRoleSeedUsesExplicitTechnicalPermissionAllowlist() throws IOException {
        Path systemAdminRoleSeed = MIGRATION_DIR.resolve("V17__seed_security_system_admin_role.sql");
        String sql = Files.readString(systemAdminRoleSeed).toLowerCase(Locale.ROOT);

        assertThat(systemAdminRoleSeed).exists().isRegularFile();
        assertThat(sql)
                .contains("insert into roles")
                .contains("'system.admin'")
                .contains("insert into role_permissions")
                .contains("'security.permission.manage'")
                .contains("'platform.sales_channel.manage'")
                .contains("'integration.provider.manage'")
                .contains("'attendance.device.manage'")
                .contains("'zatca.profile.manage'")
                .doesNotContain("permission.domain not in")
                .doesNotContain("insert into user_roles");
    }

    private static List<Path> seedMigrations() throws IOException {
        return allMigrations().stream()
                .filter(path -> path.getFileName().toString().contains("__seed_"))
                .toList();
    }

    private static List<Path> allMigrations() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".sql")).sorted().toList();
        }
    }

    private static String executableSql(Path migration) throws IOException {
        String sql = Files.readString(migration);
        sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return sql.replaceAll("(?m)--.*$", " ");
    }
}
