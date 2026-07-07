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
        List<Path> migrations;
        try (var files = Files.list(MIGRATION_DIR)) {
            migrations = files.filter(path -> path.getFileName().toString().endsWith(".sql")).toList();
        }

        assertThat(migrations).isNotEmpty();

        for (Path migration : migrations) {
            String sql = Files.readString(migration);

            assertThat(sql)
                    .as("Migration must not use sequential numeric IDs: %s", migration.getFileName())
                    .doesNotContain("BIGSERIAL")
                    .doesNotContain(" bigserial")
                    .doesNotContain("SERIAL")
                    .doesNotContain(" serial")
                    .doesNotContain("id BIGINT")
                    .doesNotContain("id INTEGER")
                    .doesNotContain("id INT ");

            assertThat(sql)
                    .as("Migration tables must declare PostgreSQL UUID primary keys: %s", migration.getFileName())
                    .doesNotContain("id PRIMARY KEY");

            if (sql.contains("CREATE TABLE")) {
                assertThat(sql)
                        .as("Table-creating migrations must declare PostgreSQL UUID primary keys: %s",
                                migration.getFileName())
                        .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()");
            }
        }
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
                .contains("CONSTRAINT ck_outlets_latitude_range")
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
}
