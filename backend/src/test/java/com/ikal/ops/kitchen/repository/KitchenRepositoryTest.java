package com.ikal.ops.kitchen.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.outlet.domain.Outlet;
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
@EntityScan(basePackageClasses = {
        IkalCompany.class,
        Brand.class,
        LegalEntity.class,
        LegalEntityCertificate.class,
        Outlet.class,
        Kitchen.class,
        BrandKitchen.class
})
@EnableJpaRepositories(basePackageClasses = {KitchenRepository.class, BrandKitchenRepository.class})
@ContextConfiguration(classes = KitchenRepositoryTest.TestApplication.class)
class KitchenRepositoryTest extends BaseIntegrationTest {

    private final KitchenRepository kitchenRepository;
    private final BrandKitchenRepository brandKitchenRepository;
    private final TestEntityManager entityManager;

    @Autowired
    KitchenRepositoryTest(
            KitchenRepository kitchenRepository,
            BrandKitchenRepository brandKitchenRepository,
            TestEntityManager entityManager) {
        this.kitchenRepository = kitchenRepository;
        this.brandKitchenRepository = brandKitchenRepository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsKitchenAndBrandKitchenLinks() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId);
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        UUID outletId = insertOutlet(companyId, brandId, legalEntityId);

        Kitchen kitchen = new Kitchen(companyId, outletId, "Main Kitchen", "المطبخ الرئيسي", KitchenType.BRAND_KITCHEN);
        kitchen.changeCapacityLevel(2);
        kitchenRepository.save(kitchen);
        entityManager.flush();

        BrandKitchen link = new BrandKitchen(brandId, kitchen.getId());
        brandKitchenRepository.save(link);
        entityManager.flush();
        entityManager.clear();

        assertThat(kitchenRepository.findAccessibleById(kitchen.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getOutletId()).isEqualTo(outletId);
                    assertThat(found.getKitchenType()).isEqualTo(KitchenType.BRAND_KITCHEN);
                    assertThat(found.getCapacityLevel()).isEqualTo(2);
                    assertThat(found.getStatus()).isEqualTo(KitchenStatus.ACTIVE);
                });

        assertThat(brandKitchenRepository.findAccessibleByBrandIdAndKitchenId(brandId, kitchen.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getBrandId()).isEqualTo(brandId);
                    assertThat(found.getKitchenId()).isEqualTo(kitchen.getId());
                    assertThat(found.getStatus()).isEqualTo(BrandKitchenStatus.ACTIVE);
                });

        assertThat(kitchenRepository.searchAccessible(
                        companyId, outletId, KitchenType.BRAND_KITCHEN.name(), KitchenStatus.ACTIVE.name(), "main"))
                .extracting(Kitchen::getId)
                .containsExactly(kitchen.getId());
    }

    @Test
    void allowsMultipleBrandsToRouteToOneKitchen() {
        UUID companyId = insertCompany();
        UUID outletBrandId = insertBrand(companyId);
        UUID routedBrandId = insertBrand(companyId);
        UUID legalEntityId = insertLegalEntity(companyId, outletBrandId);
        UUID outletId = insertOutlet(companyId, outletBrandId, legalEntityId);
        Kitchen kitchen = kitchenRepository.save(
                new Kitchen(companyId, outletId, "Shared", "Shared Arabic", KitchenType.SHARED_KITCHEN));
        Kitchen unrelatedKitchen = kitchenRepository.save(
                new Kitchen(companyId, outletId, "Prep", "Prep Arabic", KitchenType.PREP_KITCHEN));
        entityManager.flush();

        brandKitchenRepository.save(new BrandKitchen(outletBrandId, kitchen.getId()));
        brandKitchenRepository.save(new BrandKitchen(routedBrandId, kitchen.getId()));
        brandKitchenRepository.save(new BrandKitchen(routedBrandId, unrelatedKitchen.getId()));
        entityManager.flush();
        entityManager.clear();

        assertThat(brandKitchenRepository.searchAccessible(
                        null, kitchen.getId(), BrandKitchenStatus.ACTIVE))
                .extracting(BrandKitchen::getBrandId)
                .containsExactlyInAnyOrder(outletBrandId, routedBrandId);
        assertThat(kitchenRepository.findAccessibleById(kitchen.getId()))
                .get()
                .extracting(Kitchen::getKitchenType)
                .isEqualTo(KitchenType.SHARED_KITCHEN);
    }

    @Test
    void resolvesOneSharedKitchenAsAnActiveOrderCandidateForEachLinkedBrand() {
        UUID companyId = insertCompany();
        UUID firstBrandId = insertBrand(companyId);
        UUID secondBrandId = insertBrand(companyId);
        UUID legalEntityId = insertLegalEntity(companyId, firstBrandId);
        UUID outletId = insertOutlet(companyId, firstBrandId, legalEntityId);
        Kitchen sharedKitchen = kitchenRepository.save(new Kitchen(companyId, outletId,
                "Shared Order Kitchen", "Shared Order Kitchen AR",
                KitchenType.SHARED_KITCHEN));
        entityManager.flush();

        brandKitchenRepository.save(new BrandKitchen(firstBrandId, sharedKitchen.getId()));
        BrandKitchen secondRoute = brandKitchenRepository.save(
                new BrandKitchen(secondBrandId, sharedKitchen.getId()));
        entityManager.flush();
        entityManager.clear();

        assertThat(kitchenRepository.findActiveBrandRoutingCandidates(
                        companyId, firstBrandId, outletId))
                .extracting(Kitchen::getId)
                .containsExactly(sharedKitchen.getId());
        assertThat(kitchenRepository.findActiveBrandRoutingCandidates(
                        companyId, secondBrandId, outletId))
                .extracting(Kitchen::getId)
                .containsExactly(sharedKitchen.getId());
        assertThat(kitchenRepository.findActiveBrandRoutingCandidates(
                        UUID.randomUUID(), firstBrandId, outletId))
                .isEmpty();
        assertThat(kitchenRepository.findActiveBrandRoutingCandidates(
                        companyId, firstBrandId, UUID.randomUUID()))
                .isEmpty();

        BrandKitchen persistedSecondRoute = brandKitchenRepository
                .findAccessibleById(secondRoute.getId()).orElseThrow();
        persistedSecondRoute.deactivate("Brand routing paused");
        entityManager.flush();
        entityManager.clear();

        assertThat(kitchenRepository.findActiveBrandRoutingCandidates(
                        companyId, firstBrandId, outletId))
                .extracting(Kitchen::getId)
                .containsExactly(sharedKitchen.getId());
        assertThat(kitchenRepository.findActiveBrandRoutingCandidates(
                        companyId, secondBrandId, outletId))
                .isEmpty();

        Kitchen persistedKitchen = kitchenRepository.findAccessibleById(
                sharedKitchen.getId()).orElseThrow();
        persistedKitchen.deactivate("Shared kitchen closed");
        entityManager.flush();
        entityManager.clear();

        assertThat(kitchenRepository.findActiveBrandRoutingCandidates(
                        companyId, firstBrandId, outletId))
                .isEmpty();
    }

    @Test
    void allowsOneBrandToRouteToMultipleKitchens() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId);
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        UUID outletId = insertOutlet(companyId, brandId, legalEntityId);
        Kitchen primaryKitchen = kitchenRepository.save(
                new Kitchen(companyId, outletId, "Primary", "Primary Arabic", KitchenType.BRAND_KITCHEN));
        Kitchen overflowKitchen = kitchenRepository.save(
                new Kitchen(companyId, outletId, "Overflow", "Overflow Arabic", KitchenType.SHARED_KITCHEN));
        entityManager.flush();

        brandKitchenRepository.save(new BrandKitchen(brandId, primaryKitchen.getId()));
        brandKitchenRepository.save(new BrandKitchen(brandId, overflowKitchen.getId()));
        entityManager.flush();
        entityManager.clear();

        assertThat(brandKitchenRepository.searchAccessible(
                        brandId, null, BrandKitchenStatus.ACTIVE))
                .extracting(BrandKitchen::getKitchenId)
                .containsExactlyInAnyOrder(primaryKitchen.getId(), overflowKitchen.getId());
    }

    @Test
    void softDeleteExcludesKitchenFromAccessibleQueries() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId);
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        UUID outletId = insertOutlet(companyId, brandId, legalEntityId);
        Kitchen kitchen = kitchenRepository.save(
                new Kitchen(companyId, outletId, "Prep", "تحضير", KitchenType.PREP_KITCHEN));
        entityManager.flush();

        kitchen.markDeleted(kitchen.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(kitchenRepository.findAccessibleById(kitchen.getId())).isEmpty();
    }

    private UUID insertCompany() {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO ikal_companies (
                            name_en, name_ar, code, country_code, timezone, default_currency, status
                        ) VALUES (
                            'Kitchen Test Co', 'Kitchen Test Co AR', :code, 'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("code", uniqueCode("KIT-CO"))
                .getSingleResult();
    }

    private UUID insertBrand(UUID companyId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO brands (
                            ikal_company_id, name_en, name_ar, brand_code, brand_type, status
                        ) VALUES (
                            :companyId, 'Kitchen Brand', 'Kitchen Brand AR', :code, 'RESTAURANT', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("code", uniqueCode("KIT-BR"))
                .getSingleResult();
    }

    private UUID insertLegalEntity(UUID companyId, UUID brandId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO legal_entities (
                            ikal_company_id, brand_id, legal_name_en, legal_name_ar,
                            commercial_registration_number, country_code, status
                        ) VALUES (
                            :companyId, :brandId, 'Kitchen LE', 'Kitchen LE AR', :cr, 'SA', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("brandId", brandId)
                .setParameter("cr", uniqueCode("CR"))
                .getSingleResult();
    }

    private UUID insertOutlet(UUID companyId, UUID brandId, UUID legalEntityId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO outlets (
                            ikal_company_id, legal_entity_id, brand_id,
                            name_en, name_ar, outlet_type, status
                        ) VALUES (
                            :companyId, :legalEntityId, :brandId,
                            'Kitchen Outlet', 'Kitchen Outlet AR', 'PHYSICAL_BRANCH', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("legalEntityId", legalEntityId)
                .setParameter("brandId", brandId)
                .getSingleResult();
    }

    private static String uniqueCode(String prefix) {
        return prefix + "-" + System.nanoTime();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
