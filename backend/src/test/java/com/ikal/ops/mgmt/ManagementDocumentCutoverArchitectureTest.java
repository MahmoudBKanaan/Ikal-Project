package com.ikal.ops.mgmt;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ManagementDocumentCutoverArchitectureTest {
    @Test
    void activeCompatibilityApisResolveDedicatedFamilyTables() throws Exception {
        String service = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/mgmt/service/ManagementDocumentService.java"));
        assertThat(service)
                .contains("DOMAIN_TABLES", "promotions", "loyalty_rules",
                        "wallet_transactions", "attendance_records",
                        "recruitment_application_notes")
                .doesNotContain("FROM management_documents", "INTO management_documents",
                        "UPDATE management_documents");
    }

    @Test
    void migrationIsIdPreservingAuditableAndFailClosed() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V204__cut_over_management_documents.sql"));
        String guards = Files.readString(Path.of(
                "src/main/resources/db/migration/V205__enforce_domain_cutover_guards.sql"));
        assertThat(migration)
                .contains("management_document_domain_links")
                .contains("source_document_id UUID PRIMARY KEY")
                .contains("management_document_migration_status")
                .contains("protect_migrated_management_document")
                .contains("active seeded management documents were not fully backfilled");
        assertThat(guards)
                .contains("BEFORE INSERT OR UPDATE OR DELETE ON management_documents")
                .contains("management_documents is historical");
    }
}
