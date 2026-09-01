package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class MigrationSafeIdempotencyTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final Path POLICY = Path.of("docs/database/MIGRATION_POLICY.md");
    private static final Pattern UPDATE_STATEMENT = Pattern.compile("(?ims)^[ \\t]*UPDATE[ \\t]+.+?;");
    private static final Pattern UNSAFE_RETRY_GUARD = Pattern.compile(
            "(?is)\\bDROP\\s+(?:TABLE|COLUMN|CONSTRAINT|INDEX)\\s+IF\\s+EXISTS\\b");
    private static final Set<String> APPROVED_UPSERT_MIGRATIONS = Set.of(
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
            "V114__seed_restricted_raw_payload_read_permission.sql",
            "V147__align_audit_read_permission.sql",
            "V152__create_brand_hero_carousels.sql",
            "V158__create_customer_loyalty_and_public_offers.sql",
            "V162__create_brand_contact_profiles.sql",
            "V165__organization_catalog_management.sql",
            "V170__customer_invoices_and_zatca_simulator.sql",
            "V171__ifm_management_completeness.sql",
            "V181__product_allergens_recipes_and_catalogue_invariants.sql",
            "V182__activate_delivery_domain.sql",
            "V184__activate_rating_moderation.sql",
            "V185__complete_content_publication_workflow.sql",
            "V186__activate_recruitment_workflows.sql",
            "V191__customer_push_notifications.sql",
            "V201__report_export_lifecycle.sql",
            "V202__dev_control_plane.sql",
            "V203__grant_dev_controls_to_seeded_dev_admin.sql",
            "V204__cut_over_management_documents.sql",
            "V214__activate_offer_campaigns_and_coupons.sql",
            "V216__activate_loyalty_and_wallet_ledgers.sql",
            "V217__create_customer_privacy_requests.sql",
            "V257__enforce_explicit_company_authorization_scope.sql",
            "V226__complete_payroll_workflows_and_accounting_posting.sql",
            "V229__restore_luqma_menu_item_catalog_relations.sql",
            "V230__reason_security_event_resolutions.sql",
            "V232__activate_settings_provider_health_access.sql",
            "V241__align_legacy_offer_permissions.sql",
            "V246__support_multi_item_offer_campaigns.sql",
            "V248__carrier_management_and_auto_assignment.sql",
            "V249__bootstrap_luqma_in_branch_cashier_prices.sql",
            "V250__reconcile_ceo_business_permissions.sql");
    private static final Set<String> APPROVED_RETRY_GUARD_MIGRATIONS = Set.of(
            "V13__finalize_security_schema_alignment.sql",
            "V105__create_customer_consent_history.sql",
            "V174__ifm_application_notes_and_interviews.sql",
            "V176__allow_invoice_xml_file_assets.sql",
            "V179__optimize_luqma_hero_carousel.sql",
            "V220__complete_recruitment_job_workflow.sql",
            "V221__activate_blacklist_case_lifecycle.sql",
            "V222__enforce_outlet_kitchen_menu_routing.sql",
            "V234__activate_waste_evidence_files.sql",
            "V240__support_reusable_specification_order_snapshots.sql",
            "V243__add_menu_category_icons.sql",
            "V244__replace_category_icon_keys_with_webp_files.sql",
            "V245__support_category_icon_file_purposes.sql",
            // Bounded removal of the legacy security.read grant from the seeded CEO role.
            "V250__reconcile_ceo_business_permissions.sql");
    private static final Set<String> IMMUTABLE_PRE_POLICY_BACKFILLS = Set.of(
            "V84__add_menu_item_normalized_search_text.sql",
            "V133__add_employee_normalized_search.sql",
            "V140__add_page_normalized_search_text.sql",
            "V141__add_customer_normalized_search_text.sql",
            "V143__add_complaint_normalized_search_text.sql",
            // Already shared before this gate was introduced; do not rewrite applied history.
            "V243__add_menu_category_icons.sql");

    @Test
    void migrationPolicyDefinesSafeIdempotencyBoundary() throws IOException {
        String policy = Files.readString(POLICY, StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");

        assertThat(policy)
                .contains("M-009")
                .contains("Idempotent only where safe")
                .contains("must not be made universally idempotent")
                .contains("Data backfills must have a restrictive `WHERE` predicate")
                .contains("Do not combine destructive operations with retry guards")
                .contains("Baseline object creation should normally fail")
                .contains("Never edit an already-shared migration");
    }

    @Test
    void newMigrationsDoNotHideDestructiveOperationsBehindRetryGuards() throws IOException {
        for (Path migration : migrations()) {
            if (APPROVED_RETRY_GUARD_MIGRATIONS.contains(migration.getFileName().toString())) {
                continue; // Explicitly reviewed replacement/removal of a known predecessor object.
            }

            String sql = executableSql(migration);
            assertThat(UNSAFE_RETRY_GUARD.matcher(sql).find())
                    .as("%s must not make destructive DDL silently retryable", migration.getFileName())
                    .isFalse();
            assertThat(sql).as(migration.getFileName().toString())
                    .doesNotMatch("(?is).*^\\s*TRUNCATE\\s+.*");
            assertThat(sql).as(migration.getFileName().toString()).doesNotContainIgnoringCase("DELETE FROM ");
        }
    }

    @Test
    void everyDataBackfillIsBoundedByAWherePredicate() throws IOException {
        for (Path migration : migrations()) {
            if (IMMUTABLE_PRE_POLICY_BACKFILLS.contains(migration.getFileName().toString())) {
                continue; // Historical checksums are immutable; enforce bounded backfills forward.
            }
            Matcher updates = UPDATE_STATEMENT.matcher(executableSql(migration));
            while (updates.find()) {
                assertThat(updates.group())
                        .as("UPDATE in %s must be a bounded, repeat-safe backfill", migration.getFileName())
                        .containsIgnoringCase("WHERE");
            }
        }
    }

    @Test
    void upsertIdempotencyIsLimitedToControlledSeedMigrations() throws IOException {
        for (Path migration : migrations()) {
            String sql = executableSql(migration);
            if (sql.toUpperCase().contains("ON CONFLICT")) {
                assertThat(migration.getFileName().toString())
                        .as("ON CONFLICT is reserved for explicitly reviewed catalog/backfill migrations")
                        .satisfies(name -> assertThat(
                                name.contains("__seed_") || APPROVED_UPSERT_MIGRATIONS.contains(name)).isTrue());
            }
        }

        for (String seed : APPROVED_UPSERT_MIGRATIONS) {
            assertThat(executableSql(MIGRATIONS.resolve(seed)))
                    .as("Approved seed %s must remain repeat-safe", seed)
                    .containsIgnoringCase("ON CONFLICT");
        }
    }

    private static List<Path> migrations() throws IOException {
        try (var files = Files.list(MIGRATIONS)) {
            return files.filter(path -> path.getFileName().toString().matches("V\\d+__.+\\.sql"))
                    .sorted()
                    .toList();
        }
    }

    private static String executableSql(Path migration) throws IOException {
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return sql.replaceAll("(?m)--.*$", " ");
    }
}
