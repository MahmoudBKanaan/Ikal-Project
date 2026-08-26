package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.Test;

class FlywayMigrationIT extends BaseIntegrationTest {
    private static final Path MIGRATIONS = Path.of("src", "main", "resources", "db", "migration");
    private static final Pattern VERSIONED = Pattern.compile("^V([1-9]\\d*)__.+\\.sql$");

    @Test
    void migrationsApplyAndValidateAgainstPostgres() {
        Flyway flyway = Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load();

        MigrateResult result = flyway.migrate();

        flyway.validate();

        assertThat(result.success).isTrue();
        assertThat(flyway.info().current().getVersion().getVersion())
                .isEqualTo(latestMigrationVersion());
    }

    @Test
    void postgresEntityTablesUseUuidPrimaryKeys() throws Exception {
        // Add UUID primary keys for all new tables.
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet rs = statement.executeQuery(
                    """
                    SELECT c.table_name, c.data_type, c.column_default
                    FROM information_schema.table_constraints tc
                    JOIN information_schema.constraint_column_usage ccu
                      ON ccu.constraint_name = tc.constraint_name
                     AND ccu.table_schema = tc.table_schema
                    JOIN information_schema.columns c
                      ON c.table_schema = tc.table_schema
                     AND c.table_name = tc.table_name
                     AND c.column_name = ccu.column_name
                    WHERE tc.table_schema = 'public'
                      AND tc.constraint_type = 'PRIMARY KEY'
                      AND c.column_name = 'id'
                    ORDER BY c.table_name
                    """)) {
                java.util.List<String> tables = new java.util.ArrayList<>();
                while (rs.next()) {
                    String table = rs.getString("table_name");
                    tables.add(table);
                    assertThat(rs.getString("data_type"))
                            .as("PK id on %s must be uuid", table)
                            .isEqualTo("uuid");
                    assertThat(rs.getString("column_default"))
                            .as("PK id on %s should default via uuid_generate_v4()", table)
                            .contains("uuid_generate_v4");
                }
                assertThat(tables)
                        .as("Expected UUID PKs on soft-deletable + event tables")
                        .contains(
                                "brands",
                                "ikal_companies",
                                "app_users",
                                "outlets",
                                "kitchens",
                                "audit_events",
                                "security_events")
                        .hasSizeGreaterThanOrEqualTo(16);
            }
        }
    }

    @Test
    void postgresDefinesIndexesOnNormalizedSearchColumns() throws Exception {
        // Add indexes on normalized search columns.
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(indexes(statement))
                    .contains(
                            "ix_brands_normalized_search_text",
                            "ix_app_users_normalized_search_text",
                            "ix_app_users_normalized_phone_search_text",
                            "ix_menu_items_normalized_search_text");
        }
    }

    @Test
    void postgresDefinesNormalizedSearchColumnsForArabicSearch() throws Exception {
        // Add normalized search columns where SKB v3 requires Arabic search.
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(columns(statement, "brands")).contains("normalized_search_text");
            assertThat(columns(statement, "menu_items")).contains("normalized_search_text");
            assertThat(columns(statement, "app_users"))
                    .contains("normalized_search_text", "normalized_phone_search_text");

            try (ResultSet functions = statement.executeQuery(
                    """
                    SELECT p.proname
                    FROM pg_proc p
                    JOIN pg_namespace n ON n.oid = p.pronamespace
                    WHERE n.nspname = 'public'
                      AND p.proname IN (
                          'ikal_normalize_arabic_search',
                          'ikal_normalize_phone_search'
                      )
                    """)) {
                java.util.List<String> names = new java.util.ArrayList<>();
                while (functions.next()) {
                    names.add(functions.getString("proname"));
                }
                assertThat(names)
                        .contains("ikal_normalize_arabic_search", "ikal_normalize_phone_search");
            }
        }
    }

    @Test
    void postgresSoftDeletableEntityTablesHaveFullBaseEntityAuditColumns() throws Exception {
        // Add created_by, updated_by, deleted_by, created_at, updated_at, deleted_at, and version consistently.
        migrateSchema();

        List<String> required = List.of(
                "created_at",
                "created_by",
                "updated_at",
                "updated_by",
                "deleted_at",
                "deleted_by",
                "version");

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            for (String table : List.of(
                    "ikal_companies",
                    "brands",
                    "legal_entities",
                    "app_users",
                    "roles",
                    "permissions",
                    "role_permissions",
                    "user_roles",
                    "access_scopes",
                    "user_access_scopes",
                    "departments",
                    "cost_centers",
                    "outlets",
                    "kitchens",
                    "brand_kitchens",
                    "legal_entity_certificates")) {
                assertThat(columns(statement, table))
                        .as("Entity table %s must have full BaseEntity audit columns", table)
                        .containsAll(required);
                assertThat(constraints(statement))
                        .as("Entity table %s must have updated_after_created + version checks", table)
                        .contains(
                                "ck_" + table + "_updated_after_created",
                                "ck_" + table + "_version_non_negative");
            }

            // Append-only: created_at only, not full mutable audit set.
            assertThat(columns(statement, "audit_events")).contains("created_at").doesNotContain("version");
            assertThat(columns(statement, "security_events")).contains("created_at").doesNotContain("version");
        }
    }

    @Test
    void postgresSoftDeletableEntityTablesHaveSoftDeleteColumns() throws Exception {
        // Add database soft-delete columns to every soft-deletable entity table.
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            for (String table : List.of(
                    "ikal_companies",
                    "brands",
                    "legal_entities",
                    "app_users",
                    "roles",
                    "permissions",
                    "role_permissions",
                    "user_roles",
                    "access_scopes",
                    "user_access_scopes",
                    "departments",
                    "cost_centers",
                    "outlets",
                    "kitchens",
                    "brand_kitchens",
                    "legal_entity_certificates")) {
                assertThat(columns(statement, table))
                        .as("Soft-deletable table %s must have soft-delete columns", table)
                        .contains("deleted_at", "deleted_by");
                assertThat(constraints(statement))
                        .as("Soft-deletable table %s must have pair constraints", table)
                        .contains(
                                "ck_" + table + "_deleted_by_requires_deleted_at",
                                "ck_" + table + "_deleted_at_requires_deleted_by");
            }

            // Append-only event tables must not soft-delete.
            assertThat(columns(statement, "audit_events"))
                    .contains("brand_id")
                    .doesNotContain("deleted_at", "deleted_by");
            assertThat(constraints(statement)).contains("fk_audit_events_brand");
            assertThat(columns(statement, "security_events"))
                    .doesNotContain("deleted_at", "deleted_by");
        }
    }

    @Test
    void postgresDefinesNonnegativeMoneyDomainConstraint() throws Exception {
        // Add database constraints for nonnegative money values.
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet domains = statement.executeQuery(
                    """
                    SELECT t.typname
                    FROM pg_type t
                    JOIN pg_namespace n ON n.oid = t.typnamespace
                    WHERE n.nspname = 'public'
                      AND t.typname IN ('ikal_nonnegative_money', 'ikal_currency_code')
                    """)) {
                java.util.List<String> names = new java.util.ArrayList<>();
                while (domains.next()) {
                    names.add(domains.getString("typname"));
                }
                assertThat(names).contains("ikal_nonnegative_money", "ikal_currency_code");
            }

            assertThatThrownBy(() -> statement.execute(
                            """
                            DO $$
                            DECLARE
                                v ikal_nonnegative_money;
                            BEGIN
                                v := -1.0000;
                            END $$;
                            """))
                    .hasMessageContaining("ikal_nonnegative_money");
        }
    }

    @Test
    void postgresDefinesNonnegativeQuantityDomainConstraints() throws Exception {
        // Add database constraints for nonnegative quantity values.
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet domains = statement.executeQuery(
                    """
                    SELECT t.typname
                    FROM pg_type t
                    JOIN pg_namespace n ON n.oid = t.typnamespace
                    WHERE n.nspname = 'public'
                      AND t.typname IN (
                          'ikal_nonnegative_int_quantity',
                          'ikal_nonnegative_quantity'
                      )
                    """)) {
                java.util.List<String> names = new java.util.ArrayList<>();
                while (domains.next()) {
                    names.add(domains.getString("typname"));
                }
                assertThat(names)
                        .contains("ikal_nonnegative_int_quantity", "ikal_nonnegative_quantity");
            }

            assertThat(constraints(statement)).contains("ck_kitchens_capacity_level_non_negative");

            assertThatThrownBy(() -> statement.execute(
                            """
                            DO $$
                            DECLARE
                                v ikal_nonnegative_int_quantity;
                            BEGIN
                                v := -1;
                            END $$;
                            """))
                    .hasMessageContaining("ikal_nonnegative_int_quantity");

            assertThatThrownBy(() -> statement.execute(
                            """
                            DO $$
                            DECLARE
                                v ikal_nonnegative_quantity;
                            BEGIN
                                v := -0.0001;
                            END $$;
                            """))
                    .hasMessageContaining("ikal_nonnegative_quantity");
        }
    }

    @Test
    void postgresDefinesOptimisticLockVersionConstraints() throws Exception {
        // Add database constraints for optimistic-lock version values.
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet domains = statement.executeQuery(
                    """
                    SELECT t.typname
                    FROM pg_type t
                    JOIN pg_namespace n ON n.oid = t.typnamespace
                    WHERE n.nspname = 'public'
                      AND t.typname = 'ikal_optimistic_lock_version'
                    """)) {
                assertThat(domains.next()).isTrue();
                assertThat(domains.getString("typname")).isEqualTo("ikal_optimistic_lock_version");
            }

            assertThat(constraints(statement))
                    .contains(
                            "ck_ikal_companies_version_non_negative",
                            "ck_brands_version_non_negative",
                            "ck_outlets_version_non_negative",
                            "ck_kitchens_version_non_negative",
                            "ck_legal_entity_certificates_version_non_negative");

            assertThatThrownBy(() -> statement.execute(
                            """
                            DO $$
                            DECLARE
                                v ikal_optimistic_lock_version;
                            BEGIN
                                v := -1;
                            END $$;
                            """))
                    .hasMessageContaining("ikal_optimistic_lock_version");
        }
    }

    @Test
    void postgresSeedsCanonicalIkalCompany() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet count = statement.executeQuery(
                    """
                    SELECT count(*) AS company_count
                    FROM ikal_companies
                    WHERE code = 'IKAL'
                    """)) {
                assertThat(count.next()).isTrue();
                assertThat(count.getInt("company_count")).isEqualTo(1);
            }

            try (ResultSet company = statement.executeQuery(
                    """
                    SELECT
                        id,
                        name_en,
                        name_ar,
                        code,
                        country_code,
                        timezone,
                        default_currency,
                        status,
                        created_at,
                        updated_at,
                        deleted_at,
                        version
                    FROM ikal_companies
                    WHERE code = 'IKAL'
                    """)) {
                assertThat(company.next()).isTrue();
                assertThat(company.getObject("id", UUID.class))
                        .isEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000001"));
                assertThat(company.getString("name_en")).isEqualTo("Ikal");
                assertThat(company.getString("name_ar")).isEqualTo("إيكال");
                assertThat(company.getString("code")).isEqualTo("IKAL");
                assertThat(company.getString("country_code")).isEqualTo("SA");
                assertThat(company.getString("timezone")).isEqualTo("Asia/Riyadh");
                assertThat(company.getString("default_currency")).isEqualTo("SAR");
                assertThat(company.getString("status")).isEqualTo("ACTIVE");
                assertThat(company.getTimestamp("created_at")).isNotNull();
                assertThat(company.getTimestamp("updated_at")).isNotNull();
                assertThat(company.getTimestamp("deleted_at")).isNull();
                assertThat(company.getLong("version")).isZero();
                assertThat(company.next()).isFalse();
            }
        }
    }

    @Test
    void postgresGeneratesUuidPrimaryKeysWhenIdsAreOmitted() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            ResultSet resultSet = statement.executeQuery(
                    """
                    INSERT INTO ikal_companies (
                        name_en,
                        name_ar,
                        code,
                        country_code,
                        timezone,
                        default_currency,
                        status
                    )
                    VALUES (
                        'Ikal UUID Test Company',
                        'Ikal UUID Test Company AR',
                        'IKAL-UUID-TEST',
                        'SA',
                        'Asia/Riyadh',
                        'SAR',
                        'ACTIVE'
                    )
                    RETURNING id
                    """);

            assertThat(resultSet.next()).isTrue();
            UUID generatedId = resultSet.getObject("id", UUID.class);

            assertThat(generatedId).isNotNull();
        }
    }

    @Test
    void postgresRejectsRowsThatViolateFoundationCheckConstraints() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO ikal_companies (
                                name_en,
                                name_ar,
                                code,
                                country_code,
                                timezone,
                                default_currency,
                                status
                            )
                            VALUES (
                                'Invalid Company',
                                'Invalid Company AR',
                                '   ',
                                'SA',
                                'Asia/Riyadh',
                                'SAR',
                                'ACTIVE'
                            )
                            """))
                    .hasMessageContaining("ck_ikal_companies_code_not_blank");
        }
    }

    @Test
    void postgresDefinesBaseAuditColumnsForEntityTables() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            ResultSet columns = statement.executeQuery(
                    """
                    SELECT column_name
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                      AND table_name = 'ikal_companies'
                      AND column_name IN (
                          'created_at',
                          'created_by',
                          'updated_at',
                          'updated_by',
                          'deleted_at',
                          'deleted_by',
                          'version'
                      )
                    """);

            assertThat(readColumnNames(columns))
                    .containsExactlyInAnyOrder(
                            "created_at",
                            "created_by",
                            "updated_at",
                            "updated_by",
                            "deleted_at",
                            "deleted_by",
                            "version");
        }
    }

    @Test
    void postgresRejectsInvalidAuditColumnState() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO ikal_companies (
                                name_en,
                                name_ar,
                                code,
                                country_code,
                                timezone,
                                default_currency,
                                status,
                                deleted_by
                            )
                            VALUES (
                                'Invalid Audit Company',
                                'Invalid Audit Company AR',
                                'IKAL-AUDIT-INVALID',
                                'SA',
                                'Asia/Riyadh',
                                'SAR',
                                'ACTIVE',
                                uuid_generate_v4()
                            )
                            """))
                    .hasMessageContaining("ck_ikal_companies_deleted_by_requires_deleted_at");
        }
    }

    @Test
    void postgresRejectsIncompleteSoftDeleteState() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO ikal_companies (
                                name_en,
                                name_ar,
                                code,
                                country_code,
                                timezone,
                                default_currency,
                                status,
                                deleted_at
                            )
                            VALUES (
                                'Incomplete Soft Delete Company',
                                'Incomplete Soft Delete Company AR',
                                'IKAL-SOFT-DELETE-INVALID',
                                'SA',
                                'Asia/Riyadh',
                                'SAR',
                                'ACTIVE',
                                now()
                            )
                            """))
                    .hasMessageContaining("ck_ikal_companies_deleted_at_requires_deleted_by");
        }
    }

    @Test
    void postgresCreatesFoundationCheckConstraints() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            ResultSet constraints = statement.executeQuery(
                    """
                    SELECT conname
                    FROM pg_constraint
                    WHERE connamespace = 'public'::regnamespace
                      AND contype = 'c'
                      AND conname IN (
                          'ck_ikal_companies_code_not_blank',
                          'ck_ikal_companies_country_code_length',
                          'ck_ikal_companies_updated_after_created',
                          'ck_brands_brand_code_not_blank',
                          'ck_legal_entities_commercial_registration_number_optional_nonblank',
                          'ck_legal_entities_country_code_format',
                          'ck_user_identities_provider_subject_not_blank',
                          'ck_roles_code_not_blank',
                          'ck_permissions_code_not_blank',
                          'ck_audit_events_action_not_blank',
                          'ck_audit_events_resource_type_not_blank',
                          'ck_audit_events_details_json_object',
                          'ck_security_events_event_type_not_blank',
                          'ck_security_events_risk_level_not_blank',
                          'ck_security_events_resolved_by_requires_resolved_at',
                          'ck_security_events_resolution_fields_together',
                          'ck_security_events_details_json_object',
                          'ck_security_events_resolved_after_created',
                          'ck_ikal_companies_deleted_at_requires_deleted_by'
                      )
                    """);

            assertThat(readStringColumn(constraints, "conname"))
                    .containsExactlyInAnyOrder(
                            "ck_ikal_companies_code_not_blank",
                            "ck_ikal_companies_country_code_length",
                            "ck_ikal_companies_updated_after_created",
                            "ck_brands_brand_code_not_blank",
                            "ck_legal_entities_commercial_registration_number_optional_nonbl",
                            "ck_legal_entities_country_code_format",
                            "ck_user_identities_provider_subject_not_blank",
                            "ck_roles_code_not_blank",
                            "ck_permissions_code_not_blank",
                            "ck_audit_events_action_not_blank",
                            "ck_audit_events_resource_type_not_blank",
                            "ck_audit_events_details_json_object",
                            "ck_security_events_event_type_not_blank",
                            "ck_security_events_risk_level_not_blank",
                            "ck_security_events_resolved_by_requires_resolved_at",
                            "ck_security_events_resolution_fields_together",
                            "ck_security_events_details_json_object",
                            "ck_security_events_resolved_after_created",
                            "ck_ikal_companies_deleted_at_requires_deleted_by");
        }
    }

    @Test
    void postgresEnforcesAuditKnowledgeBaseMigrationConstraints() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID companyId = insertCompany(statement);

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO audit_events (
                                ikal_company_id,
                                action,
                                resource_type
                            )
                            VALUES (
                                uuid_generate_v4(),
                                'audit.export',
                                'report'
                            )
                            """))
                    .hasMessageContaining("fk_audit_events_ikal_company");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO audit_events (
                                ikal_company_id,
                                action,
                                resource_type
                            )
                            VALUES (
                                '%s',
                                'audit.export',
                                '   '
                            )
                            """.formatted(companyId)))
                    .hasMessageContaining("ck_audit_events_resource_type_not_blank");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO audit_events (
                                ikal_company_id,
                                action,
                                details_json
                            )
                            VALUES (
                                '%s',
                                'audit.export',
                                '"csv"'::jsonb
                            )
                            """.formatted(companyId)))
                    .hasMessageContaining("ck_audit_events_details_json_object");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO security_events (
                                ikal_company_id,
                                event_type,
                                risk_level,
                                created_at,
                                resolved_at,
                                resolved_by
                            )
                            VALUES (
                                '%s',
                                'auth.login.failed',
                                'high',
                                now(),
                                now() - interval '1 minute',
                                gen_random_uuid()
                            )
                            """.formatted(companyId)))
                    .hasMessageContaining("ck_security_events_resolved_after_created");
        }
    }

    @Test
    void postgresPreventsAuditEventUpdatesDeletesAndTruncates() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID companyId = insertCompany(statement);
            UUID eventId;
            try (ResultSet resultSet = statement.executeQuery(
                    """
                    INSERT INTO audit_events (
                        ikal_company_id,
                        action,
                        resource_type,
                        details_json
                    )
                    VALUES (
                        '%s',
                        'audit.export',
                        'report',
                        '{"format":"csv"}'::jsonb
                    )
                    RETURNING id
                    """.formatted(companyId))) {
                assertThat(resultSet.next()).isTrue();
                eventId = resultSet.getObject("id", UUID.class);
            }

            assertThatThrownBy(() -> statement.execute(
                            """
                            UPDATE audit_events
                            SET details_json = '{"format":"xlsx"}'::jsonb
                            WHERE id = '%s'
                            """.formatted(eventId)))
                    .hasMessageContaining("audit_events are append-only");

            assertThatThrownBy(() -> statement.execute(
                            """
                            DELETE FROM audit_events
                            WHERE id = '%s'
                            """.formatted(eventId)))
                    .hasMessageContaining("audit_events are append-only");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO audit_events (
                                id,
                                ikal_company_id,
                                action,
                                resource_type,
                                details_json
                            )
                            VALUES (
                                '%s',
                                '%s',
                                'audit.replacement',
                                'report',
                                '{"format":"pdf"}'::jsonb
                            )
                            ON CONFLICT (id) DO UPDATE
                            SET action = EXCLUDED.action,
                                details_json = EXCLUDED.details_json
                            """.formatted(eventId, companyId)))
                    .as("upsert must not bypass the audit update trigger")
                    .hasMessageContaining("audit_events are append-only");

            assertThatThrownBy(() -> statement.execute("TRUNCATE TABLE audit_events"))
                    .hasMessageContaining("audit_events are append-only");

            try (ResultSet resultSet = statement.executeQuery(
                    """
                    SELECT action, resource_type, details_json::text AS details_json
                    FROM audit_events
                    WHERE id = '%s'
                    """.formatted(eventId))) {
                assertThat(resultSet.next()).isTrue();
                assertThat(resultSet.getString("action")).isEqualTo("audit.export");
                assertThat(resultSet.getString("resource_type")).isEqualTo("report");
                assertThat(resultSet.getString("details_json")).isEqualTo("{\"format\": \"csv\"}");
            }
        }
    }

    @Test
    void postgresProtectsSecurityEventsExceptResolutionFields() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID companyId = insertCompany(statement);
            UUID resolverId;
            try (ResultSet resultSet = statement.executeQuery(
                    """
                    INSERT INTO app_users (
                        email,
                        display_name,
                        status,
                        ikal_company_id,
                        user_type
                    )
                    VALUES (
                        'security-resolver-%s@ikal.test',
                        'Security Resolver',
                        'ACTIVE',
                        '%s',
                        'INTERNAL'
                    )
                    RETURNING id
                    """.formatted(UUID.randomUUID(), companyId))) {
                assertThat(resultSet.next()).isTrue();
                resolverId = resultSet.getObject("id", UUID.class);
            }
            UUID eventId;
            try (ResultSet resultSet = statement.executeQuery(
                    """
                    INSERT INTO security_events (ikal_company_id, event_type, risk_level)
                    VALUES ('%s', 'auth.login.failed', 'HIGH')
                    RETURNING id
                    """.formatted(companyId))) {
                assertThat(resultSet.next()).isTrue();
                eventId = resultSet.getObject("id", UUID.class);
            }

            statement.execute(
                    """
                    UPDATE security_events
                    SET resolved_at = now(), resolved_by = '%s'
                    WHERE id = '%s'
                    """.formatted(resolverId, eventId));

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO security_events (
                                ikal_company_id,
                                event_type,
                                risk_level,
                                resolved_at
                            )
                            VALUES ('%s', 'auth.invalid.partial_resolution', 'HIGH', now())
                            """.formatted(companyId)))
                    .hasMessageContaining("ck_security_events_resolution_fields_together");

            assertThatThrownBy(() -> statement.execute(
                            """
                            UPDATE security_events
                            SET event_type = 'auth.login.tampered'
                            WHERE id = '%s'
                            """.formatted(eventId)))
                    .hasMessageContaining("security_events are append-only except resolution fields");

            assertThatThrownBy(() -> statement.execute(
                            """
                            DELETE FROM security_events
                            WHERE id = '%s'
                            """.formatted(eventId)))
                    .hasMessageContaining("security_events are append-only except resolution fields");

            assertThatThrownBy(() -> statement.execute("TRUNCATE TABLE security_events"))
                    .hasMessageContaining("security_events are append-only except resolution fields");

            try (ResultSet resultSet = statement.executeQuery(
                    """
                    SELECT event_type, resolved_at, resolved_by
                    FROM security_events
                    WHERE id = '%s'
                    """.formatted(eventId))) {
                assertThat(resultSet.next()).isTrue();
                assertThat(resultSet.getString("event_type")).isEqualTo("auth.login.failed");
                assertThat(resultSet.getTimestamp("resolved_at")).isNotNull();
                assertThat(resultSet.getObject("resolved_by", UUID.class)).isEqualTo(resolverId);
            }
        }
    }

    @Test
    void postgresCreatesFoundationIndexes() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            ResultSet indexes = statement.executeQuery(
                    """
                    SELECT indexname
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                      AND indexname IN (
                          'ix_brands_ikal_company_id',
                          'ix_brands_status',
                          'ix_legal_entities_ikal_company_id',
                          'ix_legal_entities_brand_id',
                          'ix_legal_entities_status',
                          'ix_audit_events_ikal_company_id_created_at',
                          'ix_audit_events_brand_id_created_at',
                          'ix_audit_events_actor_user_id_created_at',
                          'ix_audit_events_request_id',
                          'ix_security_events_ikal_company_id_created_at',
                          'ix_security_events_actor_user_id_created_at',
                          'ix_security_events_request_id',
                          'ix_security_events_unresolved',
                          'ix_ikal_companies_deleted_at'
                      )
                    """);

            assertThat(readStringColumn(indexes, "indexname"))
                    .containsExactlyInAnyOrder(
                            "ix_brands_ikal_company_id",
                            "ix_brands_status",
                            "ix_legal_entities_ikal_company_id",
                            "ix_legal_entities_brand_id",
                            "ix_legal_entities_status",
                            "ix_audit_events_ikal_company_id_created_at",
                            "ix_audit_events_brand_id_created_at",
                            "ix_audit_events_actor_user_id_created_at",
                            "ix_audit_events_request_id",
                            "ix_security_events_ikal_company_id_created_at",
                            "ix_security_events_actor_user_id_created_at",
                            "ix_security_events_request_id",
                            "ix_security_events_unresolved",
                            "ix_ikal_companies_deleted_at");
        }
    }

    @Test
    void postgresCreatesOrganizationOperationalTablesWithScopeColumnsAndIndexes() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(columns(statement, "outlets"))
                    .contains(
                            "id",
                            "ikal_company_id",
                            "legal_entity_id",
                            "brand_id",
                            "name_en",
                            "name_ar",
                            "outlet_type",
                            "status",
                            "created_at",
                            "created_by",
                            "updated_at",
                            "updated_by",
                            "deleted_at",
                            "deleted_by",
                            "version");
            assertThat(columns(statement, "kitchens"))
                    .contains(
                            "id",
                            "ikal_company_id",
                            "outlet_id",
                            "name_en",
                            "name_ar",
                            "kitchen_type",
                            "capacity_level",
                            "status",
                            "created_at",
                            "deleted_at",
                            "version");
            assertThat(columns(statement, "brand_kitchens"))
                    .contains(
                            "id",
                            "brand_id",
                            "kitchen_id",
                            "status",
                            "created_at",
                            "deleted_at",
                            "version");

            assertThat(constraints(statement))
                    .contains(
                            "ck_outlets_name_en_not_blank",
                            "ck_outlets_deleted_at_requires_deleted_by",
                            "ck_kitchens_capacity_level_non_negative",
                            "ck_kitchens_deleted_at_requires_deleted_by",
                            "uq_brand_kitchens_brand_kitchen",
                            "ck_brand_kitchens_deleted_at_requires_deleted_by");
            assertThat(indexes(statement))
                    .contains(
                            "ix_outlets_ikal_company_id",
                            "ix_outlets_legal_entity_id",
                            "ix_outlets_brand_id",
                            "ix_kitchens_ikal_company_id",
                            "ix_kitchens_outlet_id",
                            "ix_brand_kitchens_brand_id",
                            "ix_brand_kitchens_kitchen_id");
        }
    }

    @Test
    void postgresEnforcesOrganizationOperationalConstraints() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID companyId = insertCompany(statement);
            UUID brandId = insertBrand(statement, companyId);
            UUID legalEntityId = insertLegalEntity(statement, companyId, brandId);
            UUID outletId = insertOutlet(statement, companyId, legalEntityId, brandId);
            UUID kitchenId = insertKitchen(statement, companyId, outletId);

            statement.execute(
                    """
                    INSERT INTO brand_kitchens (brand_id, kitchen_id, status)
                    VALUES ('%s', '%s', 'ACTIVE')
                    """.formatted(brandId, kitchenId));

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO outlets (
                                ikal_company_id,
                                legal_entity_id,
                                brand_id,
                                name_en,
                                name_ar,
                                outlet_type,
                                latitude,
                                status
                            )
                            VALUES (
                                '%s',
                                '%s',
                                '%s',
                                'Invalid Outlet',
                                'Invalid Outlet AR',
                                'PHYSICAL',
                                100,
                                'ACTIVE'
                            )
                            """.formatted(companyId, legalEntityId, brandId)))
                    .hasMessageContaining("ck_outlets_latitude_range");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO outlets (
                                ikal_company_id,
                                legal_entity_id,
                                brand_id,
                                name_en,
                                name_ar,
                                outlet_type,
                                longitude,
                                status
                            )
                            VALUES (
                                '%s',
                                '%s',
                                '%s',
                                'Invalid Outlet Longitude',
                                'Invalid Outlet Longitude AR',
                                'PHYSICAL',
                                200,
                                'ACTIVE'
                            )
                            """.formatted(companyId, legalEntityId, brandId)))
                    .hasMessageContaining("ck_outlets_longitude_range");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO kitchens (
                                ikal_company_id,
                                outlet_id,
                                name_en,
                                name_ar,
                                kitchen_type,
                                capacity_level,
                                status
                            )
                            VALUES (
                                '%s',
                                '%s',
                                'Invalid Kitchen',
                                'Invalid Kitchen AR',
                                'MAIN',
                                -1,
                                'ACTIVE'
                            )
                            """.formatted(companyId, outletId)))
                    .hasMessageContaining("ck_kitchens_capacity_level_non_negative");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO brand_kitchens (brand_id, kitchen_id, status)
                            VALUES ('%s', '%s', 'ACTIVE')
                            """.formatted(brandId, kitchenId)))
                    .hasMessageContaining("uq_brand_kitchens_brand_kitchen");
        }
    }

    @Test
    void postgresEnforcesLegalEntityKnowledgeBaseMigrationConstraints() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID companyId = insertCompany(statement);
            UUID brandId = insertBrand(statement, companyId);

            assertThatThrownBy(() -> statement.execute(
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
                            VALUES (
                                '%s',
                                '%s',
                                'Invalid Legal Entity',
                                '   ',
                                'CR-LEGAL-INVALID-AR',
                                'SA',
                                'ACTIVE'
                            )
                            """.formatted(companyId, brandId)))
                    .hasMessageContaining("ck_legal_entities_legal_name_ar_not_blank");

            statement.execute(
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
                    VALUES (
                        '%s',
                        '%s',
                        'Valid Legal Entity',
                        'Valid Legal Entity AR',
                        'CR-LEGAL-UNIQUE',
                        'SA',
                        'ACTIVE'
                    )
                    """.formatted(companyId, brandId));

            assertThatThrownBy(() -> statement.execute(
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
                            VALUES (
                                '%s',
                                '%s',
                                'Duplicate Legal Entity',
                                'Duplicate Legal Entity AR',
                                'CR-LEGAL-UNIQUE',
                                'SA',
                                'ACTIVE'
                            )
                            """.formatted(companyId, brandId)))
                    .hasMessageContaining("uq_legal_entities_commercial_registration_number");
        }
    }

    @Test
    void postgresCreatesLegalEntityCertificateTableWithConstraintsAndIndexes() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            assertThat(columns(statement, "legal_entity_certificates"))
                    .contains(
                            "id",
                            "legal_entity_id",
                            "type",
                            "file_secret_ref",
                            "issued_at",
                            "expires_at",
                            "status",
                            "created_at",
                            "created_by",
                            "updated_at",
                            "updated_by",
                            "deleted_at",
                            "deleted_by",
                            "version");
            assertThat(constraints(statement))
                    .contains(
                            "ck_legal_entity_certificates_type_not_blank",
                            "ck_legal_entity_certificates_file_secret_ref_not_blank",
                            "ck_legal_entity_certificates_status_not_blank",
                            "ck_legal_entity_certificates_status_valid",
                            "ck_legal_entity_certificates_valid_date_range",
                            "ck_legal_entity_certificates_deleted_at_requires_deleted_by");
            assertThat(indexes(statement))
                    .contains(
                            "ix_legal_entity_certificates_legal_entity_id",
                            "ix_legal_entity_certificates_type",
                            "ix_legal_entity_certificates_status",
                            "ix_legal_entity_certificates_expires_at",
                            "ix_legal_entity_certificates_deleted_at");
        }
    }

    @Test
    void postgresEnforcesLegalEntityCertificateConstraints() throws Exception {
        migrateSchema();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            UUID companyId = insertCompany(statement);
            UUID brandId = insertBrand(statement, companyId);
            UUID legalEntityId = insertLegalEntity(statement, companyId, brandId);

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO legal_entity_certificates (
                                legal_entity_id,
                                type,
                                file_secret_ref,
                                issued_at,
                                expires_at,
                                status
                            )
                            VALUES (
                                '%s',
                                'VAT_REGISTRATION',
                                'secret://vat',
                                DATE '2026-12-31',
                                DATE '2026-01-01',
                                'ACTIVE'
                            )
                            """.formatted(legalEntityId)))
                    .hasMessageContaining("ck_legal_entity_certificates_valid_date_range");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO legal_entity_certificates (
                                legal_entity_id,
                                type,
                                file_secret_ref,
                                issued_at,
                                expires_at,
                                status,
                                deleted_at
                            )
                            VALUES (
                                '%s',
                                'VAT_REGISTRATION',
                                'secret://vat',
                                DATE '2026-01-01',
                                DATE '2026-12-31',
                                'ACTIVE',
                                now()
                            )
                            """.formatted(legalEntityId)))
                    .hasMessageContaining("ck_legal_entity_certificates_deleted_at_requires_deleted_by");

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO legal_entity_certificates (
                                legal_entity_id, type, file_secret_ref,
                                issued_at, expires_at, status
                            )
                            VALUES (
                                '%s', 'VAT_REGISTRATION', '/tmp/plain-certificate.pdf',
                                DATE '2026-01-01', DATE '2026-12-31', 'ACTIVE'
                            )
                            """.formatted(legalEntityId)))
                    .hasMessageContaining(
                            "ck_legal_entity_certificates_file_secret_ref_format");
        }
    }

    private static java.util.List<String> readColumnNames(ResultSet resultSet) throws Exception {
        return readStringColumn(resultSet, "column_name");
    }

    private static java.util.List<String> readStringColumn(ResultSet resultSet, String columnName) throws Exception {
        java.util.List<String> columnNames = new java.util.ArrayList<>();
        while (resultSet.next()) {
            columnNames.add(resultSet.getString(columnName));
        }
        return columnNames;
    }

    private static UUID insertCompany(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                INSERT INTO ikal_companies (
                    name_en,
                    name_ar,
                    code,
                    country_code,
                    timezone,
                    default_currency,
                    status
                )
                VALUES (
                    'Audit Migration Company',
                    'Audit Migration Company AR',
                    'AUD-MIG-%s',
                    'SA',
                    'Asia/Riyadh',
                    'SAR',
                    'ACTIVE'
                )
                RETURNING id
                """.formatted(UUID.randomUUID()))) {
            assertThat(resultSet.next()).isTrue();
            return resultSet.getObject("id", UUID.class);
        }
    }

    private static UUID insertBrand(Statement statement, UUID companyId) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                INSERT INTO brands (
                    ikal_company_id,
                    name_en,
                    name_ar,
                    brand_code,
                    brand_type,
                    status
                )
                VALUES (
                    '%s',
                    'Organization Migration Brand',
                    'Organization Migration Brand AR',
                    'ORG-MIG-BRAND-%s',
                    'RESTAURANT',
                    'ACTIVE'
                )
                RETURNING id
                """.formatted(companyId, UUID.randomUUID()))) {
            assertThat(resultSet.next()).isTrue();
            return resultSet.getObject("id", UUID.class);
        }
    }

    private static UUID insertLegalEntity(Statement statement, UUID companyId, UUID brandId) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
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
                VALUES (
                    '%s',
                    '%s',
                    'Organization Migration Legal Entity',
                    'Organization Migration Legal Entity AR',
                    'CR-%s',
                    'SA',
                    'ACTIVE'
                )
                RETURNING id
                """.formatted(companyId, brandId, UUID.randomUUID()))) {
            assertThat(resultSet.next()).isTrue();
            return resultSet.getObject("id", UUID.class);
        }
    }

    private static UUID insertOutlet(
            Statement statement,
            UUID companyId,
            UUID legalEntityId,
            UUID brandId) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                INSERT INTO outlets (
                    ikal_company_id,
                    legal_entity_id,
                    brand_id,
                    name_en,
                    name_ar,
                    outlet_type,
                    latitude,
                    longitude,
                    status
                )
                VALUES (
                    '%s',
                    '%s',
                    '%s',
                    'Organization Migration Outlet',
                    'Organization Migration Outlet AR',
                    'PHYSICAL',
                    24.713600,
                    46.675300,
                    'ACTIVE'
                )
                RETURNING id
                """.formatted(companyId, legalEntityId, brandId))) {
            assertThat(resultSet.next()).isTrue();
            return resultSet.getObject("id", UUID.class);
        }
    }

    private static UUID insertKitchen(Statement statement, UUID companyId, UUID outletId) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                INSERT INTO kitchens (
                    ikal_company_id,
                    outlet_id,
                    name_en,
                    name_ar,
                    kitchen_type,
                    capacity_level,
                    status
                )
                VALUES (
                    '%s',
                    '%s',
                    'Organization Migration Kitchen',
                    'Organization Migration Kitchen AR',
                    'MAIN',
                    1,
                    'ACTIVE'
                )
                RETURNING id
                """.formatted(companyId, outletId))) {
            assertThat(resultSet.next()).isTrue();
            return resultSet.getObject("id", UUID.class);
        }
    }

    private static java.util.List<String> columns(Statement statement, String tableName) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = '%s'
                """.formatted(tableName))) {
            return readStringColumn(resultSet, "column_name");
        }
    }

    private static java.util.List<String> constraints(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT conname
                FROM pg_constraint
                WHERE connamespace = 'public'::regnamespace
                """)) {
            return readStringColumn(resultSet, "conname");
        }
    }

    private static java.util.List<String> indexes(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT indexname
                FROM pg_indexes
                WHERE schemaname = 'public'
                """)) {
            return readStringColumn(resultSet, "indexname");
        }
    }

    private static void migrateSchema() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load()
                .migrate();
    }

    private static String latestMigrationVersion() {
        try (var files = Files.list(MIGRATIONS)) {
            return files.map(path -> VERSIONED.matcher(path.getFileName().toString()))
                    .filter(Matcher::matches)
                    .map(matcher -> matcher.group(1))
                    .max((left, right) -> Integer.compare(
                            Integer.parseInt(left), Integer.parseInt(right)))
                    .orElseThrow(() -> new IllegalStateException("no Flyway migrations found"));
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("cannot inspect Flyway migrations", exception);
        }
    }
}
