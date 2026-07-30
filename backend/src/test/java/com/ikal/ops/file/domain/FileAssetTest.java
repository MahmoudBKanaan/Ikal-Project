package com.ikal.ops.file.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.exception.UploadException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FileAssetTest {

    @Test
    void createsPendingCompanyScopedAssetWithSkbMetadata() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID uploaderId = UUID.randomUUID();
        String storageKey = OpaqueStorageKey.generate();

        FileAsset asset = new FileAsset(
                companyId, null, brandId, " customer photo.png ", "menu-photo.png",
                storageKey, " IMAGE/PNG ", 4096,
                FilePurpose.MENU_IMAGE, uploaderId);

        assertThat(asset.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(asset.getLegalEntityId()).isNull();
        assertThat(asset.getBrandId()).isEqualTo(brandId);
        assertThat(asset.getOriginalFilename()).isEqualTo("customer photo.png");
        assertThat(asset.getSafeDisplayFilename()).isEqualTo("menu-photo.png");
        assertThat(asset.getStorageKey()).isEqualTo(storageKey);
        assertThat(asset.getContentType()).isEqualTo("image/png");
        assertThat(asset.getSizeBytes()).isEqualTo(4096);
        assertThat(asset.getPurpose()).isEqualTo(FilePurpose.MENU_IMAGE);
        assertThat(asset.getScanStatus()).isEqualTo(FileScanStatus.PENDING);
        assertThat(asset.getStatus()).isEqualTo(FileStatus.PENDING);
        assertThat(asset.getUploadedBy()).isEqualTo(uploaderId);
        assertThat(asset.getUploadedAt()).isNotNull();
    }

    @Test
    void recordsOptionalUploaderIdentity() {
        UUID uploaderId = UUID.randomUUID();
        FileAsset attributed = new FileAsset(
                UUID.randomUUID(), null, null, "menu.png", "menu.png",
                OpaqueStorageKey.generate(), "image/png", 10,
                FilePurpose.MENU_IMAGE, uploaderId);
        FileAsset systemCreated = new FileAsset(
                UUID.randomUUID(), null, null, "import.csv", "import.csv",
                OpaqueStorageKey.generate(), "text/csv", 10,
                FilePurpose.OTHER, null);

        assertThat(attributed.getUploadedBy()).isEqualTo(uploaderId);
        assertThat(systemCreated.getUploadedBy()).isNull();
    }

    @Test
    void recordsUploadCreationTimestamp() {
        Instant beforeCreation = Instant.now();
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null, "menu.png", "menu.png",
                OpaqueStorageKey.generate(), "image/png", 10,
                FilePurpose.MENU_IMAGE, null);
        Instant afterCreation = Instant.now();

        assertThat(asset.getUploadedAt())
                .isAfterOrEqualTo(beforeCreation)
                .isBeforeOrEqualTo(afterCreation);
    }

    @Test
    void enforcesSafeDisplayFilenameAndNonnegativeSize() {
        assertThat(asset("../secret.pdf", 10).getSafeDisplayFilename()).isEqualTo("..secret.pdf");
        assertThat(asset("folder\\secret.pdf", 10).getSafeDisplayFilename())
                .isEqualTo("foldersecret.pdf");
        assertThatThrownBy(() -> asset("safe.pdf", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sizeBytes must be non-negative");
    }

    @Test
    void requiresIkalCompanyOwnership() {
        assertThatThrownBy(() -> new FileAsset(
                        null, null, null, "original.pdf", "safe.pdf", OpaqueStorageKey.generate(),
                        "application/pdf", 10, FilePurpose.OTHER, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
    }

    @Test
    void permitsCompanyScopedAssetWithoutLegalEntity() {
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null, "company-policy.pdf", "company-policy.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 128,
                FilePurpose.OTHER, null);

        assertThat(asset.getLegalEntityId()).isNull();
        assertThat(asset.getBrandId()).isNull();
        assertThat(asset.getIkalCompanyId()).isNotNull();
    }

    @Test
    void permitsLegalEntityAssetWithoutBrand() {
        UUID legalEntityId = UUID.randomUUID();
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), legalEntityId, null,
                "registration-certificate.pdf", "registration-certificate.pdf",
                OpaqueStorageKey.generate(),
                "application/pdf", 512, FilePurpose.LEGAL_ENTITY_CERTIFICATE, null);

        assertThat(asset.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(asset.getBrandId()).isNull();
    }

    @Test
    void preservesRequiredOriginalFilenameSeparatelyFromSafeDisplayFilename() {
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null,
                "  Customer Upload (final).PDF  ", "customer-upload-final.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 64,
                FilePurpose.OTHER, null);

        assertThat(asset.getOriginalFilename()).isEqualTo("Customer Upload (final).PDF");
        assertThat(asset.getSafeDisplayFilename()).isEqualTo("customer-upload-final.pdf");
        assertThatThrownBy(() -> new FileAsset(
                        UUID.randomUUID(), null, null, " ", "safe.pdf", OpaqueStorageKey.generate(),
                        "application/pdf", 1, FilePurpose.OTHER, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("originalFilename is required");
        assertThatThrownBy(() -> new FileAsset(
                        UUID.randomUUID(), null, null, "x".repeat(256), "safe.pdf",
                        OpaqueStorageKey.generate(), "application/pdf", 1, FilePurpose.OTHER, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("value exceeds maximum length 255");
    }

    @Test
    void validatesAndNormalizesSafeDisplayFilename() {
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null, "Original.PNG", "  menu-image.png  ",
                OpaqueStorageKey.generate(), "image/png", 10,
                FilePurpose.MENU_IMAGE, null);

        assertThat(asset.getSafeDisplayFilename()).isEqualTo("menu-image.png");
        assertThatThrownBy(() -> asset(" ", 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("safeDisplayFilename is required");
        assertThatThrownBy(() -> asset(".", 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("safeDisplayFilename is invalid");
        assertThatThrownBy(() -> asset("..", 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("safeDisplayFilename is invalid");
        assertThat(asset("folder/file.pdf", 1).getSafeDisplayFilename())
                .isEqualTo("folderfile.pdf");
        assertThat(asset("file\u0000.pdf", 1).getSafeDisplayFilename())
                .isEqualTo("file.pdf");
        assertThatThrownBy(() -> asset("x".repeat(256), 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("value exceeds maximum length 255");
    }

    @Test
    void preservesArabicFilenameAfterRemovingUnsafeCharacters() {
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null, "قائمة الصيف.png",
                "  قائمة/الصيف\\الجديدة\u0000.png  ", OpaqueStorageKey.generate(),
                "image/png", 128, FilePurpose.MENU_IMAGE, null);

        assertThat(asset.getSafeDisplayFilename()).isEqualTo("قائمةالصيفالجديدة.png");
    }

    @Test
    void removesPathSeparatorsFromUploadedFilenames() {
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null, "../uploads\\قائمة.png",
                "../display\\قائمة.png", OpaqueStorageKey.generate(),
                "image/png", 128, FilePurpose.CONTENT_IMAGE, null);

        assertThat(asset.getOriginalFilename()).isEqualTo("..uploadsقائمة.png");
        assertThat(asset.getSafeDisplayFilename()).isEqualTo("..displayقائمة.png");
        assertThat(asset.getOriginalFilename()).doesNotContain("/", "\\");
        assertThat(asset.getSafeDisplayFilename()).doesNotContain("/", "\\");
    }

    @Test
    void removesControlCharactersFromUploadedFilenames() {
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null, "تقرير\u0000\r\n\tنهائي.pdf",
                "تقرير\u0000\r\n\tنهائي.pdf", OpaqueStorageKey.generate(),
                "application/pdf", 128, FilePurpose.EMPLOYEE_DOCUMENT, null);

        assertThat(asset.getOriginalFilename()).isEqualTo("تقريرنهائي.pdf");
        assertThat(asset.getSafeDisplayFilename()).isEqualTo("تقريرنهائي.pdf");
        assertThat(asset.getOriginalFilename().chars())
                .noneMatch(Character::isISOControl);
        assertThat(asset.getSafeDisplayFilename().chars())
                .noneMatch(Character::isISOControl);
    }

    @Test
    void validatesUploadedFilenameExtensionsBeforeCreatingMetadata() {
        assertThatThrownBy(() -> new FileAsset(
                        UUID.randomUUID(), null, null, "payload.exe", "payload.exe",
                        OpaqueStorageKey.generate(), "application/octet-stream", 1,
                        FilePurpose.OTHER, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filename extension is not allowed");
        assertThatThrownBy(() -> new FileAsset(
                        UUID.randomUUID(), null, null, "photo.png", "photo.jpg",
                        OpaqueStorageKey.generate(), "image/png", 1,
                        FilePurpose.CONTENT_IMAGE, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filename extensions must match");
    }

    @Test
    void requiresOpaqueServerGeneratedStorageKey() {
        String first = OpaqueStorageKey.generate();
        String second = OpaqueStorageKey.generate();

        assertThat(first)
                .matches("files/[0-9a-f-]{36}")
                .isNotEqualTo(second)
                .doesNotContain("original", "menu-image.png");
        assertThat(OpaqueStorageKey.requireValid("  " + first.toUpperCase() + "  "))
                .isEqualTo(first);
        assertThatThrownBy(() -> OpaqueStorageKey.requireValid("menu/customer-photo.png"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("storageKey must be an opaque server-generated key");
        assertThatThrownBy(() -> OpaqueStorageKey.requireValid("files/../secret"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("storageKey must be an opaque server-generated key");
        assertThatThrownBy(() -> OpaqueStorageKey.requireValid(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("storageKey is required");
    }

    @Test
    void neverAcceptsOriginalFilenameAsStorageKey() {
        String opaqueKey = OpaqueStorageKey.generate();

        assertThatThrownBy(() -> new FileAsset(
                        UUID.randomUUID(), null, null, opaqueKey.toUpperCase(), "safe.bin",
                        opaqueKey, "application/octet-stream", 1, FilePurpose.OTHER, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("originalFilename must never be used as storageKey");

        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null, "customer-photo.png", "customer-photo.png",
                opaqueKey, "image/png", 1, FilePurpose.CONTENT_IMAGE, null);
        assertThat(asset.getStorageKey()).isNotEqualToIgnoringCase(asset.getOriginalFilename());
    }

    @Test
    void normalizesAndValidatesConcreteMimeContentType() {
        FileAsset asset = new FileAsset(
                UUID.randomUUID(), null, null, "photo.png", "photo.png",
                OpaqueStorageKey.generate(), "  IMAGE/PNG  ", 10,
                FilePurpose.MENU_IMAGE, null);

        assertThat(asset.getContentType()).isEqualTo("image/png");
        assertThatThrownBy(() -> new FileAsset(
                        UUID.randomUUID(), null, null, "photo.png", "photo.png",
                        OpaqueStorageKey.generate(), "application/pdf", 10,
                        FilePurpose.MENU_IMAGE, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType does not match filename extension");
        assertThatThrownBy(() -> fileWithContentType(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType is required");
        assertThatThrownBy(() -> fileWithContentType("image"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType must be a concrete MIME media type");
        assertThatThrownBy(() -> fileWithContentType("image/*"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType must be a concrete MIME media type");
        assertThatThrownBy(() -> fileWithContentType("text/plain; charset=UTF-8"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType must be a concrete MIME media type");
        assertThatThrownBy(() -> fileWithContentType("image/png\r\nX-Unsafe: value"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType must be a concrete MIME media type");
    }

    @Test
    void storesFileSizeAsNonnegativeLongBytes() {
        FileAsset empty = asset("empty.bin", 0);
        FileAsset large = asset("large.bin", Long.MAX_VALUE);

        assertThat(empty.getSizeBytes()).isZero();
        assertThat(large.getSizeBytes()).isEqualTo(Long.MAX_VALUE);
        assertThatThrownBy(() -> asset("negative.bin", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sizeBytes must be non-negative");
    }

    @Test
    void requiresOneSkbFilePurpose() {
        for (FilePurpose purpose : FilePurpose.values()) {
            FileAsset asset = new FileAsset(
                    UUID.randomUUID(), null, null, "original.bin", "file.bin",
                    OpaqueStorageKey.generate(), "application/octet-stream", 1,
                    purpose, null);
            assertThat(asset.getPurpose()).isEqualTo(purpose);
        }

        assertThatThrownBy(() -> new FileAsset(
                        UUID.randomUUID(), null, null, "original.bin", "file.bin",
                        OpaqueStorageKey.generate(), "application/octet-stream", 1,
                        null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("purpose is required");
    }

    @Test
    void controlsCleanInfectedAndFailedScanLifecycles() {
        FileAsset clean = asset("menu.png", 10);
        assertThat(clean.isVirusScanPending()).isTrue();
        assertThat(clean.hasPassedVirusScan()).isFalse();
        clean.markVirusScanPassed();
        assertThat(clean.getScanStatus()).isEqualTo(FileScanStatus.CLEAN);
        assertThat(clean.getStatus()).isEqualTo(FileStatus.ACTIVE);
        assertThat(clean.isVirusScanPending()).isFalse();
        assertThat(clean.hasPassedVirusScan()).isTrue();
        assertThatThrownBy(clean::markInfected)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("File scan has already completed");

        FileAsset infected = asset("cv.pdf", 10);
        assertThat(infected.isVirusScanPending()).isTrue();
        infected.markInfected();
        assertThat(infected.getScanStatus()).isEqualTo(FileScanStatus.INFECTED);
        assertThat(infected.getStatus()).isEqualTo(FileStatus.REJECTED);
        assertThat(infected.hasPassedVirusScan()).isFalse();

        FileAsset failed = asset("document.pdf", 10);
        assertThat(failed.isVirusScanPending()).isTrue();
        assertThat(failed.hasVirusScanFailed()).isFalse();
        failed.markVirusScanFailed();
        assertThat(failed.getScanStatus()).isEqualTo(FileScanStatus.FAILED);
        assertThat(failed.getStatus()).isEqualTo(FileStatus.QUARANTINED);
        assertThat(failed.hasPassedVirusScan()).isFalse();
        assertThat(failed.hasVirusScanFailed()).isTrue();
        assertThatThrownBy(failed::requireVirusScanPassedForDownload)
                .isInstanceOfSatisfying(UploadException.class, exception ->
                        assertThat(exception.reason()).contains(
                                UploadException.UploadFailureReason.SCAN_FAILED));
        assertThatThrownBy(failed::markVirusScanPassed)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("File scan has already completed");
        UUID deletingUserId = UUID.randomUUID();
        failed.delete(deletingUserId);
        assertThat(failed.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(failed.hasVirusScanFailed()).isFalse();
        assertThat(failed.getDeletedAt()).isNotNull();
        assertThat(failed.getDeletedBy()).isEqualTo(deletingUserId);
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(FileAsset.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(FileAsset.class.getAnnotation(Table.class).name()).isEqualTo("file_assets");
        assertThat(IkalScopedEntity.class.isAssignableFrom(FileAsset.class)).isTrue();
        Column companyColumn = IkalScopedEntity.class
                .getDeclaredField("ikalCompanyId")
                .getAnnotation(Column.class);
        assertThat(companyColumn.name()).isEqualTo("ikal_company_id");
        assertThat(companyColumn.nullable()).isFalse();
        assertThat(companyColumn.updatable()).isFalse();
        Constructor<FileAsset> constructor = FileAsset.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("legalEntityId", "legal_entity_id", true);
        assertField("brandId", "brand_id", true);
        assertField("originalFilename", "original_filename", false);
        assertField("safeDisplayFilename", "safe_display_filename", false);
        assertField("storageKey", "storage_key", false);
        assertField("contentType", "content_type", false);
        assertField("sizeBytes", "size_bytes", false);
        assertField("purpose", "purpose", false);
        assertField("scanStatus", "scan_status", false);
        assertField("status", "status", false);
        assertField("uploadedBy", "uploaded_by", true);
        assertField("uploadedAt", "uploaded_at", false);
        assertThat(field("purpose").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
        assertThat(field("scanStatus").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
    }

    private static FileAsset asset(String safeFilename, long size) {
        String originalFilename = safeFilename != null
                        && safeFilename.lastIndexOf('.') > 0
                        && safeFilename.length() <= 255
                ? safeFilename
                : "original.pdf";
        String contentType = safeFilename != null && safeFilename.toLowerCase().endsWith(".png")
                ? "image/png"
                : safeFilename != null && safeFilename.toLowerCase().endsWith(".bin")
                        ? "application/octet-stream"
                        : "application/pdf";
        return new FileAsset(
                UUID.randomUUID(), null, null, originalFilename, safeFilename,
                OpaqueStorageKey.generate(), contentType, size,
                FilePurpose.OTHER, null);
    }

    private static FileAsset fileWithContentType(String contentType) {
        return new FileAsset(
                UUID.randomUUID(), null, null, "original.bin", "file.bin",
                OpaqueStorageKey.generate(), contentType, 1, FilePurpose.OTHER, null);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return FileAsset.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
