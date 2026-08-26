package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.validation.FileSignatureValidator;
import com.ikal.ops.file.validation.FileSizeValidator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class FileAssetImplementationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V88__create_file_assets.sql");

    @Test
    void definesExactSkbFilePurposesAndControlledLifecycleValues() {
        assertThat(FilePurpose.values()).extracting(Enum::name).containsExactly(
                "MENU_IMAGE", "CATEGORY_ICON", "BRAND_IMAGE", "BANNER_IMAGE", "CV", "EMPLOYEE_DOCUMENT",
                "LEGAL_ENTITY_CERTIFICATE", "CONTENT_IMAGE", "PROFILE_IMAGE",
                "COMPLAINT_ATTACHMENT", "CUSTOMER_INVOICE_PDF", "CUSTOMER_INVOICE_XML",
                "REPORT_EXPORT", "WASTE_EVIDENCE", "OTHER");
        assertThat(FileScanStatus.values()).extracting(Enum::name)
                .containsExactly("PENDING", "CLEAN", "INFECTED", "FAILED");
        assertThat(FileStatus.values()).extracting(Enum::name)
                .containsExactly("PENDING", "ACTIVE", "QUARANTINED", "REJECTED", "DELETED");
    }

    @Test
    void migrationCreatesScopedConstrainedAndIndexedFileMetadata() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE file_assets")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("legal_entity_id UUID REFERENCES legal_entities(id)")
                .contains("brand_id UUID REFERENCES brands(id)")
                .contains("uploaded_by UUID REFERENCES app_users(id)")
                .contains("CONSTRAINT uq_file_assets_storage_key UNIQUE (storage_key)")
                .contains("ck_file_assets_size_non_negative")
                .contains("ck_file_assets_lifecycle_consistent")
                .contains("ix_file_assets_company_purpose_status");
    }

    @Test
    void safeResponseNeverExposesStorageKeyOrOriginalClientFilename() {
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains(
                        "ikalCompanyId", "safeDisplayFilename", "contentType", "sizeBytes",
                        "purpose")
                .doesNotContain("storageKey", "originalFilename");
    }

    @Test
    void legalEntityScopeIsOptionalInSchemaEntityAndResponse() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        jakarta.persistence.Column column = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("legalEntityId")
                .getAnnotation(jakarta.persistence.Column.class);

        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isTrue();
        assertThat(sql)
                .contains("legal_entity_id UUID REFERENCES legal_entities(id)")
                .doesNotContain("legal_entity_id UUID NOT NULL");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("legalEntityId");
    }

    @Test
    void brandScopeIsOptionalInSchemaEntityAndResponse() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        jakarta.persistence.Column column = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("brandId")
                .getAnnotation(jakarta.persistence.Column.class);

        assertThat(column.name()).isEqualTo("brand_id");
        assertThat(column.nullable()).isTrue();
        assertThat(sql)
                .contains("brand_id UUID REFERENCES brands(id)")
                .doesNotContain("brand_id UUID NOT NULL");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("brandId");
    }

    @Test
    void originalFilenameIsRequiredMetadataButNotPartOfSafeResponse() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        jakarta.persistence.Column column = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("originalFilename")
                .getAnnotation(jakarta.persistence.Column.class);

        assertThat(column.name()).isEqualTo("original_filename");
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(sql)
                .contains("original_filename VARCHAR(255) NOT NULL")
                .contains("ck_file_assets_original_filename_not_blank")
                .contains("ck_file_assets_original_filename_no_path")
                .contains("position('/' in original_filename) = 0")
                .contains("position(chr(92) in original_filename) = 0")
                .contains("ck_file_assets_original_filename_no_control")
                .contains("original_filename !~ '[[:cntrl:]]'")
                .contains("ck_file_assets_original_filename_extension_valid")
                .contains("ck_file_assets_safe_display_filename_extension_valid")
                .contains("original_filename ~* '\\.[a-z0-9]{1,16}$'")
                .contains("'apk', 'app', 'bat', 'class', 'cmd', 'com'")
                .contains("'php', 'pl', 'ps1', 'py', 'rb', 'reg', 'scr', 'sh'");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("originalFilename");
    }

    @Test
    void safeDisplayFilenameIsRequiredPathFreeMetadataExposedInSafeResponse() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        jakarta.persistence.Column column = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("safeDisplayFilename")
                .getAnnotation(jakarta.persistence.Column.class);

        assertThat(column.name()).isEqualTo("safe_display_filename");
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(sql)
                .contains("safe_display_filename VARCHAR(255) NOT NULL")
                .contains("ck_file_assets_safe_display_filename_not_blank")
                .contains("ck_file_assets_safe_display_filename_no_path")
                .contains("position('/' in safe_display_filename) = 0")
                .contains("position(chr(92) in safe_display_filename) = 0")
                .contains("safe_display_filename NOT IN ('.', '..')")
                .contains("safe_display_filename !~ '[[:cntrl:]]'");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("safeDisplayFilename");
    }

    @Test
    void storageKeyIsUniqueOpaqueAndNeverExposed() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        jakarta.persistence.Column column = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("storageKey")
                .getAnnotation(jakarta.persistence.Column.class);

        assertThat(column.name()).isEqualTo("storage_key");
        assertThat(column.nullable()).isFalse();
        assertThat(column.unique()).isTrue();
        assertThat(sql)
                .contains("CONSTRAINT uq_file_assets_storage_key UNIQUE (storage_key)")
                .contains("ck_file_assets_storage_key_opaque")
                .contains("storage_key ~ '^files/[0-9a-f]")
                .contains("ck_file_assets_storage_key_not_original_filename")
                .contains("lower(storage_key) <> lower(btrim(original_filename))");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("storageKey");
    }

    @Test
    void contentTypeIsRequiredValidatedAndExposedAsSafeMetadata() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        jakarta.persistence.Column column = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("contentType")
                .getAnnotation(jakarta.persistence.Column.class);

        assertThat(column.name()).isEqualTo("content_type");
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(sql)
                .contains("content_type VARCHAR(255) NOT NULL")
                .contains("ck_file_assets_content_type_not_blank")
                .contains("ck_file_assets_content_type_valid")
                .contains("ck_file_assets_content_type_matches_extension")
                .contains("WHEN 'png' THEN content_type = 'image/png'")
                .contains("WHEN 'pdf' THEN content_type = 'application/pdf'")
                .contains("WHEN 'docx' THEN content_type =")
                .contains("WHEN 'csv' THEN content_type IN ('text/csv', 'application/csv')");
        String invoiceXmlMigration = Files.readString(
                Path.of("src", "main", "resources", "db", "migration",
                        "V176__allow_invoice_xml_file_assets.sql"),
                StandardCharsets.UTF_8);
        assertThat(invoiceXmlMigration)
                .contains("WHEN 'xml' THEN content_type IN ('application/xml', 'text/xml')");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("contentType");
    }

    @Test
    void fileSizeUsesNonnegativeBigintAndIsExposedAsSafeMetadata() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        java.lang.reflect.Field field = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("sizeBytes");
        jakarta.persistence.Column column = field.getAnnotation(jakarta.persistence.Column.class);

        assertThat(field.getType()).isEqualTo(long.class);
        assertThat(column.name()).isEqualTo("size_bytes");
        assertThat(column.nullable()).isFalse();
        assertThat(sql)
                .contains("size_bytes BIGINT NOT NULL")
                .contains("ck_file_assets_size_non_negative CHECK (size_bytes >= 0)");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("sizeBytes");
    }

    @Test
    void purposeIsRequiredEnumMetadataAndSafeResponseField() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        java.lang.reflect.Field field = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("purpose");
        jakarta.persistence.Column column = field.getAnnotation(jakarta.persistence.Column.class);
        jakarta.persistence.Enumerated enumerated =
                field.getAnnotation(jakarta.persistence.Enumerated.class);

        assertThat(column.name()).isEqualTo("purpose");
        assertThat(column.nullable()).isFalse();
        assertThat(enumerated.value()).isEqualTo(jakarta.persistence.EnumType.STRING);
        assertThat(sql)
                .contains("purpose VARCHAR(50) NOT NULL")
                .contains("ck_file_assets_purpose_valid")
                .contains(
                        "'MENU_IMAGE'", "'BRAND_IMAGE'", "'BANNER_IMAGE'", "'CV'",
                        "'EMPLOYEE_DOCUMENT'", "'LEGAL_ENTITY_CERTIFICATE'",
                        "'CONTENT_IMAGE'", "'OTHER'");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("purpose");
    }

    @Test
    void scanStatusIsRequiredStringEnumWithSafeLifecycleConstraints() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        java.lang.reflect.Field field = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("scanStatus");
        jakarta.persistence.Column column = field.getAnnotation(jakarta.persistence.Column.class);
        jakarta.persistence.Enumerated enumerated =
                field.getAnnotation(jakarta.persistence.Enumerated.class);

        assertThat(column.name()).isEqualTo("scan_status");
        assertThat(column.nullable()).isFalse();
        assertThat(enumerated.value()).isEqualTo(jakarta.persistence.EnumType.STRING);
        assertThat(sql)
                .contains("scan_status VARCHAR(50) NOT NULL DEFAULT 'PENDING'")
                .contains("ck_file_assets_scan_status_valid")
                .contains("'PENDING', 'CLEAN', 'INFECTED', 'FAILED'")
                .contains("ck_file_assets_lifecycle_consistent")
                .contains("status <> 'ACTIVE' OR scan_status = 'CLEAN'")
                .contains("status <> 'QUARANTINED' OR scan_status = 'FAILED'")
                .contains("status <> 'REJECTED' OR scan_status = 'INFECTED'");
        assertThat(com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredMethod("isVirusScanPending")
                .getReturnType()).isEqualTo(boolean.class);
        assertThat(com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredMethod("markVirusScanPassed")
                .getReturnType()).isEqualTo(void.class);
        assertThat(com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredMethod("hasPassedVirusScan")
                .getReturnType()).isEqualTo(boolean.class);
        assertThat(com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredMethod("markVirusScanFailed")
                .getReturnType()).isEqualTo(void.class);
        assertThat(com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredMethod("hasVirusScanFailed")
                .getReturnType()).isEqualTo(boolean.class);
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("scanStatus");
    }

    @Test
    void fileStatusIsRequiredStringEnumWithControlledDatabaseLifecycle() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        java.lang.reflect.Field field = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("status");
        jakarta.persistence.Column column = field.getAnnotation(jakarta.persistence.Column.class);
        jakarta.persistence.Enumerated enumerated =
                field.getAnnotation(jakarta.persistence.Enumerated.class);

        assertThat(column.name()).isEqualTo("status");
        assertThat(column.nullable()).isFalse();
        assertThat(enumerated.value()).isEqualTo(jakarta.persistence.EnumType.STRING);
        assertThat(sql)
                .contains("status VARCHAR(50) NOT NULL DEFAULT 'PENDING'")
                .contains("ck_file_assets_status_valid")
                .contains("'PENDING', 'ACTIVE', 'QUARANTINED', 'REJECTED', 'DELETED'")
                .contains("status <> 'PENDING' OR scan_status = 'PENDING'")
                .contains("status <> 'ACTIVE' OR scan_status = 'CLEAN'")
                .contains("status <> 'QUARANTINED' OR scan_status = 'FAILED'")
                .contains("status <> 'REJECTED' OR scan_status = 'INFECTED'");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("status");
    }

    @Test
    void uploadedByIsNullableIndexedUserReferenceExposedInSafeMetadata() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        jakarta.persistence.Column column = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("uploadedBy")
                .getAnnotation(jakarta.persistence.Column.class);

        assertThat(column.name()).isEqualTo("uploaded_by");
        assertThat(column.nullable()).isTrue();
        assertThat(sql)
                .contains("uploaded_by UUID REFERENCES app_users(id)")
                .doesNotContain("uploaded_by UUID NOT NULL")
                .contains("CREATE INDEX ix_file_assets_uploaded_by ON file_assets (uploaded_by)");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("uploadedBy");
    }

    @Test
    void uploadedAtIsRequiredImmutableInstantWithDatabaseDefaultAndIndex() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        java.lang.reflect.Field field = com.ikal.ops.file.domain.FileAsset.class
                .getDeclaredField("uploadedAt");
        jakarta.persistence.Column column = field.getAnnotation(jakarta.persistence.Column.class);

        assertThat(field.getType()).isEqualTo(java.time.Instant.class);
        assertThat(column.name()).isEqualTo("uploaded_at");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(sql)
                .contains("uploaded_at TIMESTAMPTZ NOT NULL DEFAULT now()")
                .contains("CREATE INDEX ix_file_assets_uploaded_at ON file_assets (uploaded_at DESC)");
        assertThat(FileAssetResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("uploadedAt");
    }

    @Test
    void magicByteValidatorIsAFileModuleComponentWithBinaryAndMimeInputs() throws Exception {
        assertThat(FileSignatureValidator.class
                .getAnnotation(org.springframework.stereotype.Component.class)).isNotNull();
        java.lang.reflect.Method validate = FileSignatureValidator.class
                .getDeclaredMethod("validate", byte[].class, String.class);

        assertThat(validate.getReturnType()).isEqualTo(void.class);
        assertThat(validate.getParameterTypes()).containsExactly(byte[].class, String.class);
    }

    @Test
    void fileSizeValidatorUsesConfiguredMultipartLimitAndActualByteCount() throws Exception {
        assertThat(FileSizeValidator.class
                .getAnnotation(org.springframework.stereotype.Component.class)).isNotNull();
        java.lang.reflect.Method validate = FileSizeValidator.class
                .getDeclaredMethod("validate", long.class, long.class);
        java.lang.reflect.Constructor<?> constructor =
                FileSizeValidator.class.getDeclaredConstructor(
                        org.springframework.util.unit.DataSize.class);
        org.springframework.beans.factory.annotation.Value configuredLimit =
                constructor.getParameters()[0]
                        .getAnnotation(org.springframework.beans.factory.annotation.Value.class);

        assertThat(validate.getReturnType()).isEqualTo(void.class);
        assertThat(configuredLimit).isNotNull();
        assertThat(configuredLimit.value())
                .isEqualTo("${spring.servlet.multipart.max-file-size:10MB}");
    }
}
