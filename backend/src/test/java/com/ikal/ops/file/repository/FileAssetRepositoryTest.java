package com.ikal.ops.file.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.support.BaseIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackageClasses = {IkalCompany.class, FileAsset.class})
@EnableJpaRepositories(basePackageClasses = FileAssetRepository.class)
@ContextConfiguration(classes = FileAssetRepositoryTest.TestApplication.class)
class FileAssetRepositoryTest extends BaseIntegrationTest {
    private final FileAssetRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    FileAssetRepositoryTest(FileAssetRepository repository, TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsAndSearchesCleanAssetWithinCompanyPurposeAndStatus() {
        UUID companyId = insertCompany("FILE-A");
        UUID otherCompanyId = insertCompany("FILE-B");
        String imageStorageKey = OpaqueStorageKey.generate();
        FileAsset image = asset(companyId, imageStorageKey, FilePurpose.MENU_IMAGE);
        image.markClean();
        repository.save(image);
        FileAsset other = asset(
                otherCompanyId, OpaqueStorageKey.generate(), FilePurpose.MENU_IMAGE);
        other.markClean();
        repository.save(other);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(
                        companyId, FilePurpose.MENU_IMAGE, FileStatus.ACTIVE))
                .extracting(FileAsset::getId)
                .containsExactly(image.getId());
        assertThat(repository.findAccessibleById(image.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getOriginalFilename()).isEqualTo("original.png");
                    assertThat(found.getSafeDisplayFilename()).isEqualTo("menu-image.png");
                    assertThat(found.getStorageKey()).isEqualTo(imageStorageKey);
                    assertThat(found.getContentType()).isEqualTo("image/png");
                    assertThat(found.getSizeBytes()).isEqualTo(1024);
                    assertThat(found.getPurpose()).isEqualTo(FilePurpose.MENU_IMAGE);
                    assertThat(found.getScanStatus()).isEqualTo(FileScanStatus.CLEAN);
                    assertThat(found.getStatus()).isEqualTo(FileStatus.ACTIVE);
                    assertThat(found.hasPassedVirusScan()).isTrue();
                    assertThat(found.getUploadedAt()).isNotNull();
                });
        assertThat(repository.findAccessibleByIdAndIkalCompanyId(image.getId(), companyId))
                .isPresent();
        assertThat(repository.findAccessibleByIdAndIkalCompanyId(image.getId(), otherCompanyId))
                .isEmpty();
    }

    @Test
    void persistsNewAssetWithPendingScanStatus() {
        UUID companyId = insertCompany("FILE-SCAN-PENDING");
        FileAsset pending = repository.save(
                asset(companyId, OpaqueStorageKey.generate(), FilePurpose.OTHER));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(pending.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getScanStatus()).isEqualTo(FileScanStatus.PENDING);
                    assertThat(found.getStatus()).isEqualTo(FileStatus.PENDING);
                    assertThat(found.isVirusScanPending()).isTrue();
                });
    }

    @ParameterizedTest(name = "persists and filters SKB file purpose {0}")
    @EnumSource(FilePurpose.class)
    void persistsEverySkbFilePurpose(FilePurpose purpose) {
        UUID companyId = insertCompany("FILE-PURPOSE-" + purpose.name());
        FileAsset asset = repository.save(
                asset(companyId, OpaqueStorageKey.generate(), purpose));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(companyId, purpose, FileStatus.PENDING))
                .singleElement()
                .satisfies(found -> {
                    assertThat(found.getId()).isEqualTo(asset.getId());
                    assertThat(found.getPurpose()).isEqualTo(purpose);
                });
    }

    @Test
    void persistsNullableUploaderReference() {
        UUID companyId = insertCompany("FILE-UPLOADER");
        UUID uploaderId = insertUser(companyId);
        FileAsset attributed = new FileAsset(
                companyId, null, null, "cv.pdf", "cv.pdf", OpaqueStorageKey.generate(),
                "application/pdf", 512, FilePurpose.CV, uploaderId);
        FileAsset unattributed = asset(
                companyId, OpaqueStorageKey.generate(), FilePurpose.OTHER);
        repository.save(attributed);
        repository.save(unattributed);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(attributed.getId()))
                .get()
                .extracting(FileAsset::getUploadedBy)
                .isEqualTo(uploaderId);
        assertThat(repository.findById(unattributed.getId()))
                .get()
                .extracting(FileAsset::getUploadedBy)
                .isNull();
    }

    @Test
    void persistsNonNullUploadTimestamp() {
        UUID companyId = insertCompany("FILE-UPLOADED-AT");
        FileAsset asset = repository.save(
                asset(companyId, OpaqueStorageKey.generate(), FilePurpose.CONTENT_IMAGE));
        java.time.Instant assignedAt = asset.getUploadedAt();
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(asset.getId()))
                .get()
                .extracting(FileAsset::getUploadedAt)
                .isNotNull()
                .satisfies(value -> assertThat((java.time.Instant) value)
                        .isCloseTo(assignedAt, within(1, java.time.temporal.ChronoUnit.MILLIS)));
    }

    @Test
    void persistsSanitizedArabicDisplayFilename() {
        UUID companyId = insertCompany("FILE-ARABIC-NAME");
        FileAsset asset = new FileAsset(
                companyId, null, null, "قائمة الصيف.png", "قائمة/الصيف\u0000.png",
                OpaqueStorageKey.generate(), "image/png", 128,
                FilePurpose.MENU_IMAGE, null);
        repository.save(asset);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(asset.getId()))
                .get()
                .extracting(FileAsset::getSafeDisplayFilename)
                .isEqualTo("قائمةالصيف.png");
    }

    @Test
    void persistsUploadedFilenamesWithoutPathSeparators() {
        UUID companyId = insertCompany("FILE-NO-PATH");
        FileAsset asset = new FileAsset(
                companyId, null, null, "folder/قائمة\\الصيف.png",
                "display/قائمة\\الصيف.png", OpaqueStorageKey.generate(), "image/png",
                128, FilePurpose.CONTENT_IMAGE, null);
        repository.save(asset);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(asset.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getOriginalFilename()).isEqualTo("folderقائمةالصيف.png");
                    assertThat(found.getSafeDisplayFilename()).isEqualTo("displayقائمةالصيف.png");
                });
    }

    @Test
    void persistsUploadedFilenamesWithoutControlCharacters() {
        UUID companyId = insertCompany("FILE-NO-CONTROL");
        FileAsset asset = new FileAsset(
                companyId, null, null, "سيرة\u0000\r\nذاتية.pdf",
                "سيرة\u0000\r\nذاتية.pdf", OpaqueStorageKey.generate(), "application/pdf",
                128, FilePurpose.CV, null);
        repository.save(asset);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(asset.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getOriginalFilename()).isEqualTo("سيرةذاتية.pdf");
                    assertThat(found.getSafeDisplayFilename()).isEqualTo("سيرةذاتية.pdf");
                });
    }

    @Test
    void persistsRejectedAndQuarantinedFileStatuses() {
        UUID companyId = insertCompany("FILE-STATUS");
        FileAsset infected = asset(companyId, OpaqueStorageKey.generate(), FilePurpose.CV);
        infected.markInfected();
        FileAsset scanFailed = asset(companyId, OpaqueStorageKey.generate(), FilePurpose.OTHER);
        scanFailed.markVirusScanFailed();
        repository.save(infected);
        repository.save(scanFailed);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(companyId, null, FileStatus.REJECTED))
                .extracting(FileAsset::getId)
                .containsExactly(infected.getId());
        assertThat(repository.searchAccessible(companyId, null, FileStatus.QUARANTINED))
                .singleElement()
                .satisfies(found -> {
                    assertThat(found.getId()).isEqualTo(scanFailed.getId());
                    assertThat(found.getScanStatus()).isEqualTo(FileScanStatus.FAILED);
                    assertThat(found.hasVirusScanFailed()).isTrue();
                });
    }

    @Test
    void excludesSoftDeletedFileAssetFromAccessibleQueries() {
        UUID companyId = insertCompany("FILE-DELETE");
        FileAsset asset = repository.save(
                asset(companyId, OpaqueStorageKey.generate(), FilePurpose.OTHER));
        entityManager.flush();
        asset.delete(asset.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findAccessibleById(asset.getId())).isEmpty();
        assertThat(repository.searchAccessible(companyId, null, null)).isEmpty();
    }

    private static FileAsset asset(UUID companyId, String storageKey, FilePurpose purpose) {
        return new FileAsset(
                companyId, null, null, "original.png", "menu-image.png", storageKey,
                "image/png", 1024, purpose, null);
    }

    private UUID insertCompany(String codePrefix) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO ikal_companies (
                            name_en, name_ar, code, country_code, timezone, default_currency, status
                        ) VALUES (
                            'File Test Co', '\u0634\u0631\u0643\u0629 \u0627\u062e\u062a\u0628\u0627\u0631 \u0627\u0644\u0645\u0644\u0641\u0627\u062a', :code,
                            'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("code", codePrefix.substring(0, Math.min(codePrefix.length(), 30))
                        + "-" + UUID.randomUUID().toString().substring(0, 12))
                .getSingleResult();
    }

    private UUID insertUser(UUID companyId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO app_users (
                            ikal_company_id, email, display_name, user_type, status
                        ) VALUES (
                            :companyId, :email, 'File Upload User', 'INTERNAL', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("email", "file-upload-" + UUID.randomUUID() + "@example.com")
                .getSingleResult();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
