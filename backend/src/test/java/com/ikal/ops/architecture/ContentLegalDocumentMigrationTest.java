package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ContentLegalDocumentMigrationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V97__create_content_legal_documents.sql");

    @Test
    void createsVersionedBilingualLegalDocumentSchema() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE legal_documents")
                .contains("document_version VARCHAR(64) NOT NULL")
                .contains("title_en VARCHAR(255) NOT NULL")
                .contains("title_ar VARCHAR(255) NOT NULL")
                .contains("body_en TEXT NOT NULL")
                .contains("body_ar TEXT NOT NULL")
                .contains("published_at TIMESTAMPTZ")
                .contains("uk_legal_documents_type_document_version")
                .contains("ck_legal_documents_document_version_format")
                .contains("ck_legal_documents_type_valid")
                .contains("ck_legal_documents_status_valid")
                .contains("ck_legal_documents_published_at_required")
                .contains("ix_legal_documents_type_status_published_at")
                .contains("prevent_legal_document_identity_change")
                .contains("trg_legal_documents_immutable_version")
                .contains("NEW.document_version IS DISTINCT FROM OLD.document_version");
    }
}
