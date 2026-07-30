package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class FlywayMigrationStructureTest {

    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");
    private static final Path FIRST_MIGRATION = MIGRATION_DIR.resolve("V1__create_foundation_tables.sql");

    @Test
    void firstFlywayMigrationExistsWithKnowledgeBaseNamingConvention() {
        assertThat(FIRST_MIGRATION)
                .exists()
                .isRegularFile()
                .hasFileName("V1__create_foundation_tables.sql");
    }

    @Test
    void firstFlywayMigrationCreatesFoundationTables() throws IOException {
        String sql = readFirstMigration();

        assertThat(sql)
                .contains("CREATE EXTENSION IF NOT EXISTS \"uuid-ossp\"")
                .contains("CREATE TABLE ikal_companies")
                .contains("CREATE TABLE brands")
                .contains("CREATE TABLE legal_entities");
    }

    @Test
    void firstFlywayMigrationUsesKnowledgeBaseColumnConventions() throws IOException {
        String sql = readFirstMigration();

        assertThat(sql)
                .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("name_ar VARCHAR(255)")
                .contains("created_at TIMESTAMPTZ NOT NULL DEFAULT now()")
                .contains("updated_at TIMESTAMPTZ NOT NULL DEFAULT now()");
    }

    @Test
    void firstFlywayMigrationDefinesFoundationScopeRelationships() throws IOException {
        String sql = readFirstMigration();

        assertThat(sql)
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)");
    }

    @Test
    void migrationsUseUuidPrimaryKeysInsteadOfSequentialNumericIds() throws IOException {
        // Add UUID primary keys for all new tables (SKB §34.2).
        List<Path> migrations;
        try (var files = Files.list(MIGRATION_DIR)) {
            migrations = files.filter(path -> path.getFileName().toString().endsWith(".sql")).toList();
        }

        assertThat(migrations).isNotEmpty();

        for (Path migration : migrations) {
            String sql = Files.readString(migration);

            String codeSql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
            StringBuilder noLineComments = new StringBuilder();
            for (String line : codeSql.split("\\R")) {
                int dash = line.indexOf("--");
                noLineComments.append(dash >= 0 ? line.substring(0, dash) : line).append('\n');
            }
            String activeSql = noLineComments.toString();

            assertThat(activeSql.toUpperCase())
                    .as("Migration must not use sequential numeric IDs: %s", migration.getFileName())
                    .doesNotContain("BIGSERIAL")
                    .doesNotContain(" ID BIGINT")
                    .doesNotContain(" ID INTEGER")
                    .doesNotContain(" ID INT ");
            // Avoid matching the word inside documentation comments; ban as SQL type token only.
            assertThat(activeSql)
                    .as("Migration must not use serial integer PK types: %s", migration.getFileName())
                    .doesNotContainPattern("(?i)(?<!\\w)SERIAL(?!\\w)");

            assertThat(activeSql)
                    .as("Migration tables must declare PostgreSQL UUID primary keys: %s", migration.getFileName())
                    .doesNotContain("id PRIMARY KEY");

            if (activeSql.contains("CREATE TABLE")) {
                assertThat(activeSql)
                        .as("Table-creating migrations must declare PostgreSQL UUID primary keys: %s",
                                migration.getFileName())
                        .containsAnyOf("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()",
                                "user_id UUID PRIMARY KEY REFERENCES app_users(id)");
            }
        }
    }

    @Test
    void uuidPrimaryKeyPolicyMigrationExists() throws IOException {
        // Add UUID primary keys for all new tables.
        Path migration = MIGRATION_DIR.resolve("V39__ensure_uuid_primary_keys_for_all_tables.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add UUID primary keys for all new tables")
                .contains("uuid_generate_v4()")
                .contains("CREATE EXTENSION IF NOT EXISTS \"uuid-ossp\"");
    }

    @Test
    void foundationConstraintMigrationUsesNamedChecksAndIndexes() throws IOException {
        Path constraintMigration = MIGRATION_DIR.resolve("V3__add_foundation_database_constraints.sql");
        String sql = Files.readString(constraintMigration);

        assertThat(constraintMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("ADD CONSTRAINT ck_ikal_companies_code_not_blank")
                .contains("ADD CONSTRAINT ck_brands_brand_code_not_blank")
                .contains("ADD CONSTRAINT ck_legal_entities_commercial_registration_number_not_blank")
                .contains("ADD CONSTRAINT ck_app_users_external_subject_not_blank")
                .contains("ADD CONSTRAINT ck_audit_events_action_not_blank")
                .contains("CREATE INDEX ix_brands_ikal_company_id")
                .contains("CREATE INDEX ix_audit_events_request_id");
    }

    @Test
    void auditColumnMigrationDefinesKnowledgeBaseBaseEntityColumns() throws IOException {
        Path auditMigration = MIGRATION_DIR.resolve("V4__add_base_audit_columns.sql");
        String sql = Files.readString(auditMigration);

        assertThat(auditMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("ADD COLUMN created_by UUID")
                .contains("ADD COLUMN updated_by UUID")
                .contains("ADD COLUMN deleted_at TIMESTAMPTZ")
                .contains("ADD COLUMN deleted_by UUID")
                .contains("ADD COLUMN version BIGINT NOT NULL DEFAULT 0")
                .contains("ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now()")
                .contains("CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL)")
                .contains("CHECK (version >= 0)");
    }

    @Test
    void softDeleteMigrationRequiresDeletedAtAndDeletedByTogether() throws IOException {
        Path softDeleteMigration = MIGRATION_DIR.resolve("V5__enforce_soft_delete_columns.sql");
        String sql = Files.readString(softDeleteMigration);

        assertThat(softDeleteMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("ADD CONSTRAINT ck_ikal_companies_deleted_at_requires_deleted_by")
                .contains("ADD CONSTRAINT ck_brands_deleted_at_requires_deleted_by")
                .contains("ADD CONSTRAINT ck_legal_entities_deleted_at_requires_deleted_by")
                .contains("ADD CONSTRAINT ck_app_users_deleted_at_requires_deleted_by")
                .contains("ADD CONSTRAINT ck_roles_deleted_at_requires_deleted_by")
                .contains("ADD CONSTRAINT ck_permissions_deleted_at_requires_deleted_by")
                .contains("CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL)");
    }

    @Test
    void appUserMigrationAlignsSecurityUserTableWithKnowledgeBase() throws IOException {
        Path appUserMigration = MIGRATION_DIR.resolve("V6__align_app_users_with_knowledge_base.sql");
        String sql = Files.readString(appUserMigration);

        assertThat(appUserMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("RENAME COLUMN external_subject TO identity_provider_subject")
                .contains("RENAME COLUMN full_name_en TO display_name")
                .contains("ADD COLUMN ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("ADD COLUMN phone VARCHAR(50)")
                .contains("ADD COLUMN mfa_enabled BOOLEAN NOT NULL DEFAULT false")
                .contains("ADD COLUMN last_login_at TIMESTAMPTZ")
                .contains("ADD CONSTRAINT ck_app_users_identity_provider_subject_not_blank")
                .contains("ADD CONSTRAINT ck_app_users_display_name_not_blank")
                .contains("CREATE INDEX ix_app_users_ikal_company_id");
    }

    @Test
    void roleMigrationAlignsSecurityRoleTableWithKnowledgeBase() throws IOException {
        Path roleMigration = MIGRATION_DIR.resolve("V7__align_roles_with_knowledge_base.sql");
        String sql = Files.readString(roleMigration);

        assertThat(roleMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("ADD COLUMN ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("DROP CONSTRAINT roles_code_key")
                .contains("ADD CONSTRAINT uq_roles_company_code UNIQUE (ikal_company_id, code)")
                .contains("CREATE INDEX ix_roles_ikal_company_id");
    }

    @Test
    void permissionMigrationAlignsSecurityPermissionTableWithKnowledgeBase() throws IOException {
        Path permissionMigration = MIGRATION_DIR.resolve("V8__align_permissions_with_knowledge_base.sql");
        String sql = Files.readString(permissionMigration);

        assertThat(permissionMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("ADD COLUMN domain VARCHAR(80) NOT NULL")
                .contains("ADD COLUMN resource VARCHAR(80) NOT NULL")
                .contains("ADD COLUMN action VARCHAR(80) NOT NULL")
                .contains("ADD CONSTRAINT ck_permissions_domain_not_blank")
                .contains("ADD CONSTRAINT ck_permissions_resource_not_blank")
                .contains("ADD CONSTRAINT ck_permissions_action_not_blank")
                .contains("CREATE INDEX ix_permissions_domain_resource_action");
    }

    @Test
    void rolePermissionMigrationCreatesSecurityJoinTable() throws IOException {
        Path rolePermissionMigration = MIGRATION_DIR.resolve("V9__create_role_permissions.sql");
        String sql = Files.readString(rolePermissionMigration);

        assertThat(rolePermissionMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE TABLE role_permissions")
                .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()")
                .contains("role_id UUID NOT NULL REFERENCES roles(id)")
                .contains("permission_id UUID NOT NULL REFERENCES permissions(id)")
                .contains("CONSTRAINT uq_role_permissions_role_permission UNIQUE (role_id, permission_id)")
                .contains("CONSTRAINT ck_role_permissions_deleted_at_requires_deleted_by")
                .contains("CONSTRAINT ck_role_permissions_version_non_negative")
                .contains("CREATE INDEX ix_role_permissions_role_id")
                .contains("CREATE INDEX ix_role_permissions_permission_id");
    }

    @Test
    void userRoleMigrationCreatesAuditedSecurityJoinTable() throws IOException {
        Path userRoleMigration = MIGRATION_DIR.resolve("V10__create_user_roles.sql");
        String sql = Files.readString(userRoleMigration);

        assertThat(userRoleMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE TABLE user_roles")
                .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()")
                .contains("user_id UUID NOT NULL REFERENCES app_users(id)")
                .contains("role_id UUID NOT NULL REFERENCES roles(id)")
                .contains("CONSTRAINT uq_user_roles_user_role UNIQUE (user_id, role_id)")
                .contains("CONSTRAINT ck_user_roles_deleted_at_requires_deleted_by")
                .contains("CONSTRAINT ck_user_roles_version_non_negative")
                .contains("CREATE INDEX ix_user_roles_user_id")
                .contains("CREATE INDEX ix_user_roles_role_id");
    }

    @Test
    void accessScopeMigrationCreatesCompanyScopedSecurityTable() throws IOException {
        Path accessScopeMigration = MIGRATION_DIR.resolve("V11__create_access_scopes.sql");
        String sql = Files.readString(accessScopeMigration);

        assertThat(accessScopeMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE TABLE access_scopes")
                .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("scope_type VARCHAR(50) NOT NULL")
                .contains("scope_id UUID NOT NULL")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("CONSTRAINT uq_access_scopes_company_type_scope UNIQUE (ikal_company_id, scope_type, scope_id)")
                .contains("CONSTRAINT ck_access_scopes_name_en_not_blank")
                .contains("CONSTRAINT ck_access_scopes_deleted_at_requires_deleted_by")
                .contains("CONSTRAINT ck_access_scopes_version_non_negative")
                .contains("CREATE INDEX ix_access_scopes_ikal_company_id")
                .contains("CREATE INDEX ix_access_scopes_scope_lookup");
    }

    @Test
    void userAccessScopeMigrationCreatesAuditedSecurityJoinTable() throws IOException {
        Path userAccessScopeMigration = MIGRATION_DIR.resolve("V12__create_user_access_scopes.sql");
        String sql = Files.readString(userAccessScopeMigration);

        assertThat(userAccessScopeMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE TABLE user_access_scopes")
                .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()")
                .contains("user_id UUID NOT NULL REFERENCES app_users(id)")
                .contains("access_scope_id UUID NOT NULL REFERENCES access_scopes(id)")
                .contains("CONSTRAINT uq_user_access_scopes_user_scope UNIQUE (user_id, access_scope_id)")
                .contains("CONSTRAINT ck_user_access_scopes_deleted_at_requires_deleted_by")
                .contains("CONSTRAINT ck_user_access_scopes_version_non_negative")
                .contains("CREATE INDEX ix_user_access_scopes_user_id")
                .contains("CREATE INDEX ix_user_access_scopes_access_scope_id");
    }

    @Test
    void finalSecurityAlignmentMigrationRemovesLegacyAppUserSchema() throws IOException {
        Path securityAlignmentMigration = MIGRATION_DIR.resolve("V13__finalize_security_schema_alignment.sql");
        String sql = Files.readString(securityAlignmentMigration);

        assertThat(securityAlignmentMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("DROP CONSTRAINT IF EXISTS ck_app_users_external_subject_not_blank")
                .contains("DROP COLUMN IF EXISTS full_name_ar");
    }

    @Test
    void securityEventMigrationCreatesKnowledgeBaseAuditSecurityTable() throws IOException {
        Path securityEventMigration = MIGRATION_DIR.resolve("V18__create_security_events.sql");
        String sql = Files.readString(securityEventMigration);

        assertThat(securityEventMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE TABLE security_events")
                .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("actor_user_id UUID REFERENCES app_users(id)")
                .contains("event_type VARCHAR(180) NOT NULL")
                .contains("risk_level VARCHAR(50) NOT NULL")
                .contains("resolved_by UUID REFERENCES app_users(id)")
                .contains("CONSTRAINT ck_security_events_event_type_not_blank")
                .contains("CONSTRAINT ck_security_events_risk_level_not_blank")
                .contains("CONSTRAINT ck_security_events_resolved_by_requires_resolved_at")
                .contains("CREATE INDEX ix_security_events_ikal_company_id_created_at")
                .contains("CREATE INDEX ix_security_events_request_id")
                .contains("CREATE INDEX ix_security_events_unresolved");
    }

    @Test
    void auditAlignmentMigrationAddsKnowledgeBaseAuditConstraints() throws IOException {
        Path auditAlignmentMigration = MIGRATION_DIR.resolve("V19__align_audit_events_with_knowledge_base.sql");
        String sql = Files.readString(auditAlignmentMigration);

        assertThat(auditAlignmentMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("ALTER TABLE audit_events")
                .contains("ADD CONSTRAINT fk_audit_events_ikal_company")
                .contains("FOREIGN KEY (ikal_company_id) REFERENCES ikal_companies(id)")
                .contains("ADD CONSTRAINT fk_audit_events_legal_entity")
                .contains("FOREIGN KEY (legal_entity_id) REFERENCES legal_entities(id)")
                .contains("ADD CONSTRAINT fk_audit_events_actor_user")
                .contains("FOREIGN KEY (actor_user_id) REFERENCES app_users(id)")
                .contains("ADD CONSTRAINT ck_audit_events_resource_type_not_blank")
                .contains("ADD CONSTRAINT ck_audit_events_details_json_object")
                .contains("ALTER TABLE security_events")
                .contains("ADD CONSTRAINT ck_security_events_resolved_after_created");
    }

    @Test
    void auditAppendOnlyMigrationPreventsAuditEventMutation() throws IOException {
        Path auditAppendOnlyMigration = MIGRATION_DIR.resolve("V20__enforce_audit_events_append_only.sql");
        String sql = Files.readString(auditAppendOnlyMigration);

        assertThat(auditAppendOnlyMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE OR REPLACE FUNCTION prevent_audit_events_mutation()")
                .contains("RAISE EXCEPTION 'audit_events are append-only'")
                .contains("CREATE TRIGGER trg_audit_events_prevent_update")
                .contains("BEFORE UPDATE ON audit_events")
                .contains("CREATE TRIGGER trg_audit_events_prevent_delete")
                .contains("BEFORE DELETE ON audit_events");
    }

    @Test
    void auditAppendOnlyProtectionAlsoPreventsTruncate() throws IOException {
        Path truncateProtection = MIGRATION_DIR.resolve("V63__protect_audit_events_from_truncate.sql");
        String sql = Files.readString(truncateProtection);

        assertThat(truncateProtection).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE TRIGGER trg_audit_events_prevent_truncate")
                .contains("BEFORE TRUNCATE ON audit_events")
                .contains("FOR EACH STATEMENT")
                .contains("EXECUTE FUNCTION prevent_audit_events_mutation()");
    }

    @Test
    void securityEventProtectionAllowsOnlyResolutionFieldUpdates() throws IOException {
        Path protection = MIGRATION_DIR.resolve("V64__protect_security_events_except_resolution.sql");
        String sql = Files.readString(protection);

        assertThat(protection).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE FUNCTION protect_security_events_append_only()")
                .contains("IF TG_OP = 'UPDATE'")
                .contains("to_jsonb(NEW) - ARRAY['status', 'resolved_at', 'resolved_by']")
                .contains("to_jsonb(OLD) - ARRAY['status', 'resolved_at', 'resolved_by']")
                .contains("RETURN NEW")
                .contains("CREATE TRIGGER trg_security_events_protect_update")
                .contains("CREATE TRIGGER trg_security_events_prevent_delete")
                .contains("CREATE TRIGGER trg_security_events_prevent_truncate")
                .contains("security_events are append-only except resolution fields");
    }

    @Test
    void securityEventResolutionFieldsMustBeStoredTogether() throws IOException {
        Path migration = MIGRATION_DIR.resolve("V66__enforce_security_event_resolution_pair.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("ALTER TABLE security_events")
                .contains("ADD CONSTRAINT ck_security_events_resolution_fields_together")
                .contains("CHECK ((resolved_at IS NULL) = (resolved_by IS NULL))");
    }

    @Test
    void securityEventDetailsMigrationAddsConstrainedJsonObject() throws IOException {
        Path migration = MIGRATION_DIR.resolve("V67__add_masked_details_to_security_events.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("ALTER TABLE security_events")
                .contains("ADD COLUMN details_json JSONB")
                .contains("ADD CONSTRAINT ck_security_events_details_json_object")
                .contains("jsonb_typeof(details_json) = 'object'");
    }

    @Test
    void organizationOperationalMigrationCreatesOutletsKitchensAndBrandAssignments() throws IOException {
        Path organizationMigration = MIGRATION_DIR.resolve("V23__create_outlets_kitchens_and_brand_kitchens.sql");
        String sql = Files.readString(organizationMigration);

        assertThat(organizationMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE TABLE outlets")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("legal_entity_id UUID NOT NULL REFERENCES legal_entities(id)")
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)")
                .contains("outlet_type VARCHAR(50) NOT NULL")
                .contains("latitude NUMERIC(9, 6)")
                .contains("longitude NUMERIC(9, 6)")
                .contains("CONSTRAINT ck_outlets_latitude_range")
                .contains("CONSTRAINT ck_outlets_longitude_range")
                .contains("CONSTRAINT ck_outlets_deleted_at_requires_deleted_by")
                .contains("CREATE TABLE kitchens")
                .contains("outlet_id UUID NOT NULL REFERENCES outlets(id)")
                .contains("kitchen_type VARCHAR(50) NOT NULL")
                .contains("CONSTRAINT ck_kitchens_capacity_level_non_negative")
                .contains("CREATE TABLE brand_kitchens")
                .contains("CONSTRAINT uq_brand_kitchens_brand_kitchen UNIQUE (brand_id, kitchen_id)")
                .contains("CREATE INDEX ix_outlets_brand_id")
                .contains("CREATE INDEX ix_kitchens_outlet_id")
                .contains("CREATE INDEX ix_brand_kitchens_kitchen_id");
    }

    @Test
    void legalEntityCertificateMigrationCreatesSensitiveCertificateTable() throws IOException {
        Path certificateMigration = MIGRATION_DIR.resolve("V25__create_legal_entity_certificates.sql");
        String sql = Files.readString(certificateMigration);

        assertThat(certificateMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("CREATE TABLE legal_entity_certificates")
                .contains("legal_entity_id UUID NOT NULL REFERENCES legal_entities(id)")
                .contains("type VARCHAR(80) NOT NULL")
                .contains("file_secret_ref VARCHAR(512) NOT NULL")
                .contains("issued_at DATE NOT NULL")
                .contains("expires_at DATE NOT NULL")
                .contains("CONSTRAINT ck_legal_entity_certificates_valid_date_range")
                .contains("CONSTRAINT ck_legal_entity_certificates_deleted_at_requires_deleted_by")
                .contains("CREATE INDEX ix_legal_entity_certificates_legal_entity_id")
                .contains("CREATE INDEX ix_legal_entity_certificates_expires_at");
    }

    @Test
    void legalEntityAlignmentMigrationEnforcesKnowledgeBaseFields() throws IOException {
        Path legalEntityMigration = MIGRATION_DIR.resolve("V26__align_legal_entities_with_knowledge_base.sql");
        String sql = Files.readString(legalEntityMigration);

        assertThat(legalEntityMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("UPDATE legal_entities")
                .contains("ALTER COLUMN legal_name_ar SET NOT NULL")
                .contains("ADD CONSTRAINT ck_legal_entities_legal_name_ar_not_blank")
                .contains("ADD CONSTRAINT uq_legal_entities_commercial_registration_number UNIQUE (commercial_registration_number)");
    }

    @Test
    void skbV3SchemaAlignmentMigrationAlignsLegalEntityBrandOutletRelationships() throws IOException {
        // Create a new Flyway migration to align the existing schema with SKB v3.
        Path skbV3Alignment = MIGRATION_DIR.resolve("V27__align_schema_with_skb_v3.sql");
        String sql = Files.readString(skbV3Alignment);

        assertThat(skbV3Alignment).exists().isRegularFile();
        assertThat(sql)
                .contains("Align existing schema with SKB v3")
                .contains("Ensure Brand can link to a legal entity when needed")
                .contains("Ensure a brand can exist without legal entity data")
                .contains("Ensure one legal entity can own multiple brands")
                .contains("do NOT add UNIQUE on legal_entity_id")
                .contains("ADD COLUMN IF NOT EXISTS legal_entity_id UUID")
                .contains("UPDATE brands b")
                .contains("SET legal_entity_id = mapped.legal_entity_id")
                .contains("fk_brands_legal_entity")
                .contains("FOREIGN KEY (legal_entity_id) REFERENCES legal_entities")
                .contains("Add indexes for brands.legal_entity_id")
                .contains("CREATE INDEX IF NOT EXISTS ix_brands_legal_entity_id ON brands (legal_entity_id)")
                .contains("Ensure legal_entities has no mandatory brand relationship")
                .doesNotContain("uq_brands_legal_entity")
                .contains("ALTER COLUMN brand_id DROP NOT NULL")
                .contains("Make outlets.legal_entity_id nullable")
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("ALTER COLUMN legal_entity_id DROP NOT NULL")
                .contains("Add indexes for outlets.legal_entity_id")
                .contains("CREATE INDEX IF NOT EXISTS ix_outlets_legal_entity_id ON outlets (legal_entity_id)")
                // Ensure all existing foreign keys remain valid after migration
                .contains("Ensure all existing foreign keys remain valid after migration")
                ;
        assertThat(stripSqlComments(sql))
                .doesNotContain("DROP COLUMN brand_id")
                .doesNotContain("DROP TABLE")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DROP CONSTRAINT");
    }

    @Test
    void nonblankBilingualNameConstraintsMigrationExists() throws IOException {
        // Add database constraints for nonblank bilingual names.
        Path migration = MIGRATION_DIR.resolve("V29__add_nonblank_bilingual_name_constraints.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for nonblank bilingual names")
                .contains("ck_roles_name_ar_not_blank")
                .contains("ck_access_scopes_name_ar_not_blank")
                .contains("btrim(name_ar)");
    }

    @Test
    void validStatusValueConstraintsMigrationExists() throws IOException {
        // Add database constraints for valid status values where practical.
        Path migration = MIGRATION_DIR.resolve("V30__add_valid_status_value_constraints.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for valid status values where practical")
                .contains("ck_brands_status_valid")
                .contains("ck_app_users_status_valid")
                .contains("status IN ('ACTIVE', 'INACTIVE')")
                .contains("status IN ('ACTIVE', 'DISABLED')");
    }

    @Test
    void latitudeLongitudeRangeConstraintsMigrationExists() throws IOException {
        // Add database constraints for latitude and longitude ranges.
        Path migration = MIGRATION_DIR.resolve("V31__add_latitude_longitude_range_constraints.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for latitude and longitude ranges")
                .contains("ck_outlets_latitude_range")
                .contains("ck_outlets_longitude_range")
                .contains("BETWEEN -90 AND 90")
                .contains("BETWEEN -180 AND 180");
    }

    @Test
    void nonnegativeMoneyValueConstraintsMigrationExists() throws IOException {
        // Add database constraints for nonnegative money values.
        Path migration = MIGRATION_DIR.resolve("V32__add_nonnegative_money_value_constraints.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for nonnegative money values")
                .contains("ikal_nonnegative_money")
                .contains("ck_ikal_nonnegative_money_value")
                .contains("VALUE >= 0")
                .contains("NUMERIC(19, 4)");
    }

    @Test
    void nonnegativeQuantityValueConstraintsMigrationExists() throws IOException {
        // Add database constraints for nonnegative quantity values.
        Path migration = MIGRATION_DIR.resolve("V33__add_nonnegative_quantity_value_constraints.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for nonnegative quantity values")
                .contains("ikal_nonnegative_int_quantity")
                .contains("ikal_nonnegative_quantity")
                .contains("ck_kitchens_capacity_level_non_negative")
                .contains("VALUE >= 0");
    }

    @Test
    void optimisticLockVersionConstraintsMigrationExists() throws IOException {
        // Add database constraints for optimistic-lock version values.
        Path migration = MIGRATION_DIR.resolve("V34__add_optimistic_lock_version_constraints.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for optimistic-lock version values")
                .contains("ikal_optimistic_lock_version")
                .contains("ck_ikal_optimistic_lock_version_value")
                .contains("ck_brands_version_non_negative")
                .contains("CHECK (version >= 0)");
    }

    @Test
    void softDeleteColumnsOnEntityTablesMigrationExists() throws IOException {
        // Add database soft-delete columns to every soft-deletable entity table.
        Path migration = MIGRATION_DIR.resolve("V35__add_soft_delete_columns_to_entity_tables.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database soft-delete columns to every soft-deletable entity table")
                .contains("ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ")
                .contains("ADD COLUMN IF NOT EXISTS deleted_by UUID")
                .contains("ck_brands_deleted_at_requires_deleted_by")
                .contains("ck_outlets_deleted_by_requires_deleted_at");
    }

    @Test
    void baseEntityAuditColumnsConsistencyMigrationExists() throws IOException {
        // Add created_by, updated_by, deleted_by, created_at, updated_at, deleted_at, and version consistently.
        Path migration = MIGRATION_DIR.resolve("V36__add_base_entity_audit_columns_consistently.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("created_by")
                .contains("updated_by")
                .contains("deleted_by")
                .contains("created_at")
                .contains("updated_at")
                .contains("deleted_at")
                .contains("version")
                .contains("consistently")
                .contains("ADD COLUMN IF NOT EXISTS created_by")
                .contains("ck_brands_updated_after_created");
    }

    @Test
    void normalizedSearchColumnsMigrationExists() throws IOException {
        // Add normalized search columns where SKB v3 requires Arabic search.
        Path migration = MIGRATION_DIR.resolve("V37__add_normalized_search_columns.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add normalized search columns where SKB v3 requires Arabic search")
                .contains("normalized_search_text")
                .contains("normalized_phone_search_text")
                .contains("ikal_normalize_arabic_search")
                .contains("ALTER TABLE brands")
                .contains("ALTER TABLE app_users");
    }

    @Test
    void normalizedSearchColumnIndexesMigrationExists() throws IOException {
        // Add indexes on normalized search columns.
        Path migration = MIGRATION_DIR.resolve("V38__add_indexes_on_normalized_search_columns.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add indexes on normalized search columns")
                .contains("ix_brands_normalized_search_text")
                .contains("ix_app_users_normalized_search_text")
                .contains("ix_app_users_normalized_phone_search_text")
                .contains("CREATE INDEX IF NOT EXISTS");
    }

    @Test
    void legalEntityRelationshipSafeMigrationExistsAndIsIdempotentDataOnly() throws IOException {
        // Migrate existing legal entity relationships safely before removing or relaxing brand_id.
        Path relationshipMigration =
                MIGRATION_DIR.resolve("V28__migrate_legal_entity_brand_relationships_safely.sql");
        String sql = Files.readString(relationshipMigration);

        assertThat(relationshipMigration).exists().isRegularFile();
        assertThat(sql)
                .contains("Migrate existing legal entity relationships safely")
                .contains("UPDATE brands b")
                .contains("b.legal_entity_id IS NULL")
                .contains("UPDATE outlets o")
                .contains("Ensure all existing foreign keys remain valid after migration");
        assertThat(stripSqlComments(sql))
                .doesNotContain("DROP COLUMN")
                .doesNotContain("DROP CONSTRAINT");
    }

    @Test
    void migrationsDefineUtcTimestampStandards() throws IOException {
        String firstMigration = readFirstMigration();
        String constraintMigration = Files.readString(MIGRATION_DIR.resolve("V3__add_foundation_database_constraints.sql"));
        String auditMigration = Files.readString(MIGRATION_DIR.resolve("V4__add_base_audit_columns.sql"));

        assertThat(firstMigration)
                .contains("created_at TIMESTAMPTZ NOT NULL DEFAULT now()")
                .contains("updated_at TIMESTAMPTZ NOT NULL DEFAULT now()");
        assertThat(constraintMigration).contains("CHECK (updated_at >= created_at)");
        assertThat(auditMigration)
                .contains("ADD COLUMN deleted_at TIMESTAMPTZ")
                .contains("ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now()");
    }

    private String readFirstMigration() throws IOException {
        return Files.readString(FIRST_MIGRATION);
    }

    private static String stripSqlComments(String sql) {
        return sql.replaceAll("(?s)/\\*.*?\\*/", " ")
                .replaceAll("(?m)--.*$", " ");
    }
}
