package com.ikal.ops.legalentity.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.legalentity.domain.CertificateType;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.legalentity.domain.LegalEntityCertificateStatus;
import com.ikal.ops.support.BaseIntegrationTest;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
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
@EntityScan(basePackageClasses = {IkalCompany.class, Brand.class, LegalEntity.class, LegalEntityCertificate.class})
@EnableJpaRepositories(basePackageClasses = LegalEntityCertificateRepository.class)
@ContextConfiguration(classes = LegalEntityCertificateRepositoryTest.TestApplication.class)
class LegalEntityCertificateRepositoryTest extends BaseIntegrationTest {

    private final LegalEntityCertificateRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    LegalEntityCertificateRepositoryTest(
            LegalEntityCertificateRepository repository,
            TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsFindsAndExcludesSoftDeletedCertificates() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "CERT-BRAND-A");
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        UUID otherLegalEntityId = insertLegalEntity(companyId, brandId);
        LegalEntityCertificate activeCertificate = new LegalEntityCertificate(
                legalEntityId,
                CertificateType.COMMERCIAL_REGISTRATION,
                "secret://cr-active",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31));
        LegalEntityCertificate deletedCertificate = new LegalEntityCertificate(
                legalEntityId,
                CertificateType.VAT_REGISTRATION,
                "secret://vat-deleted",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 6, 30));
        LegalEntityCertificate otherCertificate = new LegalEntityCertificate(
                otherLegalEntityId,
                CertificateType.ZATCA,
                "secret://zatca-other",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 3, 31));

        repository.save(activeCertificate);
        repository.save(deletedCertificate);
        repository.save(otherCertificate);
        entityManager.flush();

        deletedCertificate.markDeleted(activeCertificate.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findAccessibleById(activeCertificate.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getLegalEntityId()).isEqualTo(legalEntityId);
                    assertThat(found.getType()).isEqualTo(CertificateType.COMMERCIAL_REGISTRATION);
                    assertThat(found.getFileSecretRef()).isEqualTo("secret://cr-active");
                    assertThat(found.getIssuedAt()).isEqualTo(LocalDate.of(2026, 1, 1));
                    assertThat(found.getExpiresAt()).isEqualTo(LocalDate.of(2026, 12, 31));
                    assertThat(found.getStatus()).isEqualTo(LegalEntityCertificateStatus.ACTIVE);
                    assertThat(found.getCreatedAt()).isNotNull();
                    assertThat(found.getUpdatedAt()).isNotNull();
                    assertThat(found.getVersion()).isNotNull();
                });
        assertThat(repository.findAccessibleById(deletedCertificate.getId())).isEmpty();
        assertThat(repository.findByLegalEntityIdAndDeletedAtIsNullOrderByExpiresAtAsc(legalEntityId))
                .extracting(LegalEntityCertificate::getId)
                .containsExactly(activeCertificate.getId());
    }

    @Test
    void findsActiveCertificatesAndExpiringCertificatesByLegalEntity() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "CERT-BRAND-B");
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        LegalEntityCertificate shortCertificate = repository.save(new LegalEntityCertificate(
                legalEntityId,
                CertificateType.VAT_REGISTRATION,
                "secret://vat-short",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 3, 31)));
        LegalEntityCertificate longCertificate = repository.save(new LegalEntityCertificate(
                legalEntityId,
                CertificateType.VAT_REGISTRATION,
                "secret://vat-long",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)));
        LegalEntityCertificate expiredCertificate = repository.save(new LegalEntityCertificate(
                legalEntityId,
                CertificateType.VAT_REGISTRATION,
                "secret://vat-expired",
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 12, 31)));
        expiredCertificate.markExpired();
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findByLegalEntityIdAndTypeAndStatusAndDeletedAtIsNullOrderByExpiresAtAsc(
                        legalEntityId,
                        CertificateType.VAT_REGISTRATION,
                        LegalEntityCertificateStatus.ACTIVE))
                .extracting(LegalEntityCertificate::getId)
                .containsExactly(shortCertificate.getId(), longCertificate.getId());
        assertThat(repository.findExpiringByLegalEntity(legalEntityId, LocalDate.of(2026, 6, 30)))
                .extracting(LegalEntityCertificate::getId)
                .containsExactly(expiredCertificate.getId(), shortCertificate.getId());
    }

    @Test
    void persistsLifecycleChanges() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "CERT-BRAND-C");
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        LegalEntityCertificate certificate = repository.save(new LegalEntityCertificate(
                legalEntityId,
                CertificateType.ZATCA,
                "secret://zatca-old",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)));
        entityManager.flush();

        certificate.markExpired();
        certificate.replaceWith("secret://zatca-new");
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(certificate.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getStatus()).isEqualTo(LegalEntityCertificateStatus.ACTIVE);
                    assertThat(found.getFileSecretRef()).isEqualTo("secret://zatca-new");
                });
    }

    private UUID insertCompany() {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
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
                            'Legal Entity Certificate Test Company',
                            'Legal Entity Certificate Test Company AR',
                            :code,
                            'SA',
                            'Asia/Riyadh',
                            'SAR',
                            'ACTIVE'
                        )
                        RETURNING id
                        """)
                .setParameter("code", uniqueCode("CERT-COMPANY"))
                .getSingleResult();
    }

    private UUID insertBrand(UUID companyId, String codePrefix) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO brands (
                            ikal_company_id,
                            name_en,
                            name_ar,
                            brand_code,
                            brand_type,
                            status
                        )
                        VALUES (
                            :companyId,
                            'Legal Entity Certificate Test Brand',
                            'Legal Entity Certificate Test Brand AR',
                            :brandCode,
                            'RESTAURANT',
                            'ACTIVE'
                        )
                        RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("brandCode", uniqueCode(codePrefix))
                .getSingleResult();
    }

    private UUID insertLegalEntity(UUID companyId, UUID brandId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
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
                            :companyId,
                            :brandId,
                            'Legal Entity Certificate Test Legal Entity',
                            'Legal Entity Certificate Test Legal Entity AR',
                            :commercialRegistrationNumber,
                            'SA',
                            'ACTIVE'
                        )
                        RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("brandId", brandId)
                .setParameter("commercialRegistrationNumber", uniqueCode("CERT-CR"))
                .getSingleResult();
    }

    private static String uniqueCode(String prefix) {
        return prefix + "-" + System.nanoTime();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
