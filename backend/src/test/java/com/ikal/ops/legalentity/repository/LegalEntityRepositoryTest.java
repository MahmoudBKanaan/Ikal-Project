package com.ikal.ops.legalentity.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import com.ikal.ops.support.BaseIntegrationTest;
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
@EntityScan(basePackageClasses = {Brand.class, LegalEntity.class, LegalEntityCertificate.class})
@EnableJpaRepositories(basePackageClasses = LegalEntityRepository.class)
@ContextConfiguration(classes = LegalEntityRepositoryTest.TestApplication.class)
class LegalEntityRepositoryTest extends BaseIntegrationTest {

    private final LegalEntityRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    LegalEntityRepositoryTest(LegalEntityRepository repository, TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsFindsAndExcludesSoftDeletedLegalEntities() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "LEGAL-BRAND-A");
        LegalEntity legalEntity = new LegalEntity(
                companyId,
                "SH Hala Trading",
                "SH Hala Trading AR",
                uniqueCode("CR-A"));
        legalEntity.updateVatNumber("VAT-100");
        legalEntity.updateNationalAddress("Riyadh 123");
        legalEntity.changeCity("Riyadh");

        UUID deletedBrandId = insertBrand(companyId, "LEGAL-BRAND-B");
        LegalEntity deletedLegalEntity = new LegalEntity(
                companyId,
                "Deleted Trading",
                "Deleted Trading AR",
                uniqueCode("CR-B"));
        repository.save(legalEntity);
        repository.save(deletedLegalEntity);
        entityManager.flush();
        linkBrandToLegalEntity(brandId, legalEntity.getId());
        linkBrandToLegalEntity(deletedBrandId, deletedLegalEntity.getId());

        deletedLegalEntity.markDeleted(legalEntity.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findByCommercialRegistrationNumber(legalEntity.getCommercialRegistrationNumber()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getIkalCompanyId()).isEqualTo(companyId);
                    assertThat(found.getBrandId()).isNull();
                    assertThat(found.getLegalNameEn()).isEqualTo("SH Hala Trading");
                    assertThat(found.getLegalNameAr()).isEqualTo("SH Hala Trading AR");
                    assertThat(found.getVatRegistrationNumber()).isEqualTo("VAT-100");
                    assertThat(found.getNationalAddress()).isEqualTo("Riyadh 123");
                    assertThat(found.getCity()).isEqualTo("Riyadh");
                    assertThat(found.getCountryCode()).isEqualTo("SA");
                    assertThat(found.getStatus()).isEqualTo(LegalEntityStatus.ACTIVE);
                    assertThat(found.getCreatedAt()).isNotNull();
                    assertThat(found.getUpdatedAt()).isNotNull();
                    assertThat(found.getVersion()).isNotNull();
                });
        assertThat(repository.findAccessibleById(legalEntity.getId())).isPresent();
        assertThat(repository.findAccessibleById(deletedLegalEntity.getId())).isEmpty();
        assertThat(repository.searchAccessible(companyId, brandId, LegalEntityStatus.ACTIVE, "hala"))
                .extracting(LegalEntity::getId)
                .containsExactly(legalEntity.getId());
        assertThat(repository.searchAccessible(companyId, deletedBrandId, null, null)).isEmpty();
    }

    @Test
    void persistsLifecycleChanges() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId, "LEGAL-BRAND-C");
        LegalEntity legalEntity = repository.save(new LegalEntity(
                companyId,
                "SH Hala Trading",
                "SH Hala Trading AR",
                uniqueCode("CR-C")));
        entityManager.flush();

        legalEntity.suspend("commercial registration hold");
        legalEntity.rename("SH Hala Holding", "SH Hala Holding AR");
        legalEntity.updateVatNumber("VAT-200");
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(legalEntity.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getStatus()).isEqualTo(LegalEntityStatus.SUSPENDED);
                    assertThat(found.getLegalNameEn()).isEqualTo("SH Hala Holding");
                    assertThat(found.getLegalNameAr()).isEqualTo("SH Hala Holding AR");
                    assertThat(found.getVatRegistrationNumber()).isEqualTo("VAT-200");
                });
    }

    @Test
    void persistsMultipleLegalEntitiesWithoutCommercialRegistrationNumbers() {
        UUID companyId = insertCompany();
        LegalEntity first = new LegalEntity(
                companyId, "Pre-registration Entity", "كيان قبل التسجيل", null);
        LegalEntity second = new LegalEntity(
                companyId, "Exempt Entity", "كيان معفى", " ");

        repository.save(first);
        repository.save(second);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(first.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getCommercialRegistrationNumber()).isNull();
                    assertThat(found.getVatRegistrationNumber()).isNull();
                    assertThat(found.getNationalAddress()).isNull();
                });
        assertThat(repository.findById(second.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getCommercialRegistrationNumber()).isNull();
                    assertThat(found.getVatRegistrationNumber()).isNull();
                    assertThat(found.getNationalAddress()).isNull();
                });
    }

    @Test
    void searchAccessibleFiltersByCompanyBrandStatusAndQuery() {
        UUID companyId = insertCompany();
        UUID otherCompanyId = insertCompany();
        UUID brandId = insertBrand(companyId, "LEGAL-BRAND-D");
        UUID otherBrandId = insertBrand(companyId, "LEGAL-BRAND-E");
        UUID otherCompanyBrandId = insertBrand(otherCompanyId, "LEGAL-BRAND-F");
        LegalEntity active = new LegalEntity(
                companyId,
                "Alpha Trading",
                "Alpha Trading AR",
                uniqueCode("CR-D"));
        LegalEntity suspended = new LegalEntity(
                companyId,
                "Beta Trading",
                "Beta Trading AR",
                uniqueCode("CR-E"));
        suspended.suspend("commercial registration hold");
        LegalEntity otherBrand = new LegalEntity(
                companyId,
                "Alpha Other Brand",
                "Alpha Other Brand AR",
                uniqueCode("CR-F"));
        LegalEntity otherCompany = new LegalEntity(
                otherCompanyId,
                "Alpha Other Company",
                "Alpha Other Company AR",
                uniqueCode("CR-G"));
        repository.save(active);
        repository.save(suspended);
        repository.save(otherBrand);
        repository.save(otherCompany);
        entityManager.flush();
        linkBrandToLegalEntity(brandId, active.getId());
        linkBrandToLegalEntity(otherBrandId, otherBrand.getId());
        linkBrandToLegalEntity(otherCompanyBrandId, otherCompany.getId());
        entityManager.clear();

        assertThat(repository.searchAccessible(companyId, brandId, LegalEntityStatus.ACTIVE, null))
                .extracting(LegalEntity::getId)
                .containsExactly(active.getId());
        assertThat(repository.searchAccessible(companyId, brandId, LegalEntityStatus.SUSPENDED, null))
                .isEmpty();
        assertThat(repository.searchAccessible(companyId, null, LegalEntityStatus.ACTIVE, "alpha"))
                .extracting(LegalEntity::getId)
                .containsExactly(otherBrand.getId(), active.getId());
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
                            'Legal Entity Test Company',
                            'Legal Entity Test Company AR',
                            :code,
                            'SA',
                            'Asia/Riyadh',
                            'SAR',
                            'ACTIVE'
                        )
                        RETURNING id
                        """)
                .setParameter("code", uniqueCode("LEGAL-COMPANY"))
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
                            'Legal Entity Test Brand',
                            'Legal Entity Test Brand AR',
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

    private void linkBrandToLegalEntity(UUID brandId, UUID legalEntityId) {
        entityManager.getEntityManager()
                .createNativeQuery("UPDATE brands SET legal_entity_id = :legalEntityId WHERE id = :brandId")
                .setParameter("legalEntityId", legalEntityId)
                .setParameter("brandId", brandId)
                .executeUpdate();
    }

    private static String uniqueCode(String prefix) {
        return prefix + "-" + System.nanoTime();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
