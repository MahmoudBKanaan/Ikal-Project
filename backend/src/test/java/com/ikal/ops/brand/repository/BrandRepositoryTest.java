package com.ikal.ops.brand.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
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
@EntityScan(basePackageClasses = {IkalCompany.class, Brand.class, LegalEntity.class, LegalEntityCertificate.class})
@EnableJpaRepositories(basePackageClasses = BrandRepository.class)
@ContextConfiguration(classes = BrandRepositoryTest.TestApplication.class)
class BrandRepositoryTest extends BaseIntegrationTest {

    private final BrandRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    BrandRepositoryTest(BrandRepository repository, TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsFindsAndExcludesSoftDeletedBrands() {
        UUID companyId = insertCompany();
        UUID otherCompanyId = insertCompany();
        Brand brand = new Brand(companyId, "SH Hala", "SH Hala AR", uniqueCode("SHH"), BrandType.RESTAURANT);
        brand.changePositioning(BrandPositioning.CORE);
        brand.updateDescription("Saudi restaurant", "Saudi restaurant AR");
        Brand deletedBrand = new Brand(companyId, "Deleted", "Deleted AR", uniqueCode("DEL"), BrandType.CLOUD);
        Brand otherCompanyBrand = new Brand(otherCompanyId, "Other", "Other AR", uniqueCode("OTH"), BrandType.RESTAURANT);

        repository.save(brand);
        repository.save(deletedBrand);
        repository.save(otherCompanyBrand);
        entityManager.flush();

        deletedBrand.markDeleted(brand.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findByBrandCode(brand.getBrandCode()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getIkalCompanyId()).isEqualTo(companyId);
                    assertThat(found.getNameEn()).isEqualTo("SH Hala");
                    assertThat(found.getNameAr()).isEqualTo("SH Hala AR");
                    assertThat(found.getBrandType()).isEqualTo(BrandType.RESTAURANT);
                    assertThat(found.getPositioning()).isEqualTo(BrandPositioning.CORE);
                    assertThat(found.getDescriptionEn()).isEqualTo("Saudi restaurant");
                    assertThat(found.getDescriptionAr()).isEqualTo("Saudi restaurant AR");
                    assertThat(found.getStatus()).isEqualTo(BrandStatus.ACTIVE);
                    assertThat(found.getCreatedAt()).isNotNull();
                    assertThat(found.getUpdatedAt()).isNotNull();
                    assertThat(found.getVersion()).isNotNull();
                });
        assertThat(repository.findAccessibleById(brand.getId())).isPresent();
        assertThat(repository.findAccessibleById(deletedBrand.getId())).isEmpty();
        assertThat(repository.searchAccessible(
                        companyId,
                        null,
                        BrandType.RESTAURANT,
                        BrandPositioning.CORE,
                        BrandStatus.ACTIVE,
                        "hala"))
                .extracting(Brand::getId)
                .containsExactly(brand.getId());
        assertThat(repository.searchAccessible(companyId, null, null, null, null, "other")).isEmpty();
    }

    @Test
    void persistsLifecycleChanges() {
        UUID companyId = insertCompany();
        Brand brand = repository.save(new Brand(
                companyId,
                "SHabab",
                "SHabab AR",
                uniqueCode("SHB"),
                BrandType.RESTAURANT));
        entityManager.flush();

        brand.deactivate("seasonal maintenance");
        brand.rename("SHabab Cloud", "SHabab Cloud AR");
        brand.changeBrandType(BrandType.CLOUD);
        brand.changePositioning(BrandPositioning.VALUE);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(brand.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getStatus()).isEqualTo(BrandStatus.INACTIVE);
                    assertThat(found.getNameEn()).isEqualTo("SHabab Cloud");
                    assertThat(found.getNameAr()).isEqualTo("SHabab Cloud AR");
                    assertThat(found.getBrandType()).isEqualTo(BrandType.CLOUD);
                    assertThat(found.getPositioning()).isEqualTo(BrandPositioning.VALUE);
                });
    }

    @Test
    void searchAccessibleFiltersByCompanyTypePositioningStatusAndQuery() {
        UUID companyId = insertCompany();
        UUID otherCompanyId = insertCompany();
        Brand coreRestaurant = new Brand(
                companyId,
                "Alpha Restaurant",
                "Alpha Restaurant AR",
                uniqueCode("A-REST"),
                BrandType.RESTAURANT);
        coreRestaurant.changePositioning(BrandPositioning.CORE);
        Brand premiumRestaurant = new Brand(
                companyId,
                "Beta Restaurant",
                "Beta Restaurant AR",
                uniqueCode("B-REST"),
                BrandType.RESTAURANT);
        premiumRestaurant.changePositioning(BrandPositioning.PREMIUM);
        Brand inactiveCloud = new Brand(
                companyId,
                "Alpha Cloud",
                "Alpha Cloud AR",
                uniqueCode("A-CLOUD"),
                BrandType.CLOUD);
        inactiveCloud.changePositioning(BrandPositioning.CORE);
        inactiveCloud.deactivate("seasonal maintenance");
        Brand otherCompanyBrand = new Brand(
                otherCompanyId,
                "Alpha Other Company",
                "Alpha Other Company AR",
                uniqueCode("A-OTHER"),
                BrandType.RESTAURANT);
        otherCompanyBrand.changePositioning(BrandPositioning.CORE);
        repository.save(coreRestaurant);
        repository.save(premiumRestaurant);
        repository.save(inactiveCloud);
        repository.save(otherCompanyBrand);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(
                        companyId,
                        null,
                        BrandType.RESTAURANT,
                        BrandPositioning.CORE,
                        BrandStatus.ACTIVE,
                        null))
                .extracting(Brand::getId)
                .containsExactly(coreRestaurant.getId());
        assertThat(repository.searchAccessible(
                        companyId,
                        null,
                        BrandType.RESTAURANT,
                        BrandPositioning.PREMIUM,
                        BrandStatus.ACTIVE,
                        null))
                .extracting(Brand::getId)
                .containsExactly(premiumRestaurant.getId());
        assertThat(repository.searchAccessible(companyId, null, null, BrandPositioning.CORE, null, "alpha"))
                .extracting(Brand::getId)
                .containsExactly(inactiveCloud.getId(), coreRestaurant.getId());
    }

    @Test
    void searchesArabicBrandNamesAcrossVariantsDiacriticsAndTatweelWithinCompanyScope() {
        UUID companyId = insertCompany();
        UUID otherCompanyId = insertCompany();
        Brand brand = repository.save(new Brand(
                companyId, "IKAL", "إِكــال", uniqueCode("IKAL-AR"), BrandType.RESTAURANT));
        repository.save(new Brand(
                otherCompanyId, "Other IKAL", "اكال", uniqueCode("OTHER-AR"),
                BrandType.RESTAURANT));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(
                        companyId, null, null, null, BrandStatus.ACTIVE, "اكال"))
                .extracting(Brand::getId)
                .containsExactly(brand.getId());

        Brand managed = repository.findById(brand.getId()).orElseThrow();
        managed.rename("Luqma", "لُقــمة");
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(
                        companyId, null, null, null, BrandStatus.ACTIVE, "لقمه"))
                .extracting(Brand::getId)
                .containsExactly(brand.getId());
        assertThat(repository.searchAccessible(
                        companyId, null, null, null, BrandStatus.ACTIVE, "اكال"))
                .isEmpty();
    }

    @Test
    void oneLegalEntityCanOwnMultipleBrands() {
        // Ensure one legal entity can own multiple brands (SKB §1.3 / §18.3).
        UUID companyId = insertCompany();
        LegalEntity legalEntity = new LegalEntity(
                companyId, "Shared Trading Co", "شركة مشتركة", uniqueCode("CR-SHARED"));
        entityManager.persist(legalEntity);
        entityManager.flush();
        UUID legalEntityId = legalEntity.getId();

        Brand first = new Brand(companyId, "Brand One", "علامة ١", uniqueCode("B1"), BrandType.RESTAURANT);
        first.assignLegalEntity(legalEntityId);
        Brand second = new Brand(companyId, "Brand Two", "علامة ٢", uniqueCode("B2"), BrandType.CLOUD);
        second.assignLegalEntity(legalEntityId);
        Brand unrelated = new Brand(companyId, "Unlinked", "غير مرتبط", uniqueCode("UN"), BrandType.RESTAURANT);
        repository.save(first);
        repository.save(second);
        repository.save(unrelated);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findAccessibleByLegalEntityId(legalEntityId))
                .extracting(Brand::getId)
                .containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(repository.searchAccessible(companyId, legalEntityId, null, null, null, null))
                .extracting(Brand::getId)
                .containsExactlyInAnyOrder(first.getId(), second.getId())
                .doesNotContain(unrelated.getId());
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
                            'Brand Test Company',
                            'Brand Test Company AR',
                            :code,
                            'SA',
                            'Asia/Riyadh',
                            'SAR',
                            'ACTIVE'
                        )
                        RETURNING id
                        """)
                .setParameter("code", uniqueCode("BRAND-COMPANY"))
                .getSingleResult();
    }

    private static String uniqueCode(String prefix) {
        return prefix + "-" + System.nanoTime();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
