package com.ikal.ops.outlet.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.support.BaseIntegrationTest;
import java.math.BigDecimal;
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
        Outlet.class
})
@EnableJpaRepositories(basePackageClasses = OutletRepository.class)
@ContextConfiguration(classes = OutletRepositoryTest.TestApplication.class)
class OutletRepositoryTest extends BaseIntegrationTest {

    private final OutletRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    OutletRepositoryTest(OutletRepository repository, TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsFindsAndExcludesSoftDeletedOutlets() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId);
        // Current Flyway schema still requires legal_entity_id on outlets; domain allows null for SKB.
        UUID legalEntityId = insertLegalEntity(companyId, brandId);

        Outlet outlet = new Outlet(companyId, brandId, "Abha Branch", "فرع أبها", OutletType.PHYSICAL_BRANCH);
        outlet.linkLegalEntity(legalEntityId);
        outlet.updateLocation("Abha", "Main St", "الشارع الرئيسي", new BigDecimal("18.216400"), new BigDecimal("42.505300"));
        Outlet deleted = new Outlet(companyId, brandId, "Deleted", "محذوف", OutletType.PICKUP_POINT);
        deleted.linkLegalEntity(legalEntityId);

        repository.save(outlet);
        repository.save(deleted);
        entityManager.flush();

        deleted.markDeleted(outlet.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findAccessibleById(outlet.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getIkalCompanyId()).isEqualTo(companyId);
                    assertThat(found.getBrandId()).isEqualTo(brandId);
                    assertThat(found.getLegalEntityId()).isEqualTo(legalEntityId);
                    assertThat(found.getNameEn()).isEqualTo("Abha Branch");
                    assertThat(found.getNameAr()).isEqualTo("فرع أبها");
                    assertThat(found.getOutletType()).isEqualTo(OutletType.PHYSICAL_BRANCH);
                    assertThat(found.getCity()).isEqualTo("Abha");
                    assertThat(found.getStatus()).isEqualTo(OutletStatus.ACTIVE);
                    assertThat(found.getCreatedAt()).isNotNull();
                    assertThat(found.getVersion()).isNotNull();
                });
        assertThat(repository.findAccessibleById(deleted.getId())).isEmpty();
        assertThat(repository.searchAccessible(
                        companyId,
                        brandId,
                        null,
                        OutletType.PHYSICAL_BRANCH.name(),
                        OutletStatus.ACTIVE.name(),
                        null,
                        "abha"))
                .extracting(Outlet::getId)
                .containsExactly(outlet.getId());
    }

    @Test
    void persistsLifecycleChanges() {
        UUID companyId = insertCompany();
        UUID brandId = insertBrand(companyId);
        UUID legalEntityId = insertLegalEntity(companyId, brandId);
        Outlet outlet = new Outlet(companyId, brandId, "Drive", "درايف", OutletType.DRIVE_THROUGH);
        outlet.linkLegalEntity(legalEntityId);
        repository.save(outlet);
        entityManager.flush();

        outlet.rename("Drive Thru", "درايف ثرو");
        outlet.changeOutletType(OutletType.CLOUD_KITCHEN_LOCATION);
        outlet.deactivate("maintenance");
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(outlet.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getNameEn()).isEqualTo("Drive Thru");
                    assertThat(found.getOutletType()).isEqualTo(OutletType.CLOUD_KITCHEN_LOCATION);
                    assertThat(found.getStatus()).isEqualTo(OutletStatus.INACTIVE);
                });
    }

    private UUID insertCompany() {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO ikal_companies (
                            name_en, name_ar, code, country_code, timezone, default_currency, status
                        ) VALUES (
                            'Outlet Test Company', 'Outlet Test Company AR', :code, 'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("code", uniqueCode("OUT-CO"))
                .getSingleResult();
    }

    private UUID insertBrand(UUID companyId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO brands (
                            ikal_company_id, name_en, name_ar, brand_code, brand_type, status
                        ) VALUES (
                            :companyId, 'Outlet Brand', 'Outlet Brand AR', :code, 'RESTAURANT', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("code", uniqueCode("OUT-BR"))
                .getSingleResult();
    }

    private UUID insertLegalEntity(UUID companyId, UUID brandId) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO legal_entities (
                            ikal_company_id, brand_id, legal_name_en, legal_name_ar,
                            commercial_registration_number, country_code, status
                        ) VALUES (
                            :companyId, :brandId, 'Outlet LE', 'Outlet LE AR',
                            :cr, 'SA', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("companyId", companyId)
                .setParameter("brandId", brandId)
                .setParameter("cr", uniqueCode("CR"))
                .getSingleResult();
    }

    private static String uniqueCode(String prefix) {
        return prefix + "-" + System.nanoTime();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
