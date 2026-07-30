package com.ikal.ops.product.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.product.domain.ProductCategory;
import com.ikal.ops.product.domain.ProductCategoryStatus;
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
@EntityScan(basePackageClasses = {IkalCompany.class, ProductCategory.class})
@EnableJpaRepositories(basePackageClasses = ProductCategoryRepository.class)
@ContextConfiguration(classes = ProductCategoryRepositoryTest.TestApplication.class)
class ProductCategoryRepositoryTest extends BaseIntegrationTest {

    private final ProductCategoryRepository repository;
    private final TestEntityManager entityManager;

    @Autowired
    ProductCategoryRepositoryTest(
            ProductCategoryRepository repository, TestEntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsAndSearchesBilingualCategoriesWithinCompany() {
        UUID companyId = insertCompany("PRODUCT-CO");
        UUID otherCompanyId = insertCompany("OTHER-CO");
        ProductCategory burgers = repository.save(
                new ProductCategory(companyId, "Burgers", "البرغر"));
        repository.save(new ProductCategory(companyId, "Drinks", "المشروبات"));
        repository.save(new ProductCategory(otherCompanyId, "Other Burgers", "برغر آخر"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.searchAccessible(companyId, ProductCategoryStatus.ACTIVE, "برغر"))
                .extracting(ProductCategory::getId)
                .containsExactly(burgers.getId());
        assertThat(repository.findAccessibleById(burgers.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getIkalCompanyId()).isEqualTo(companyId);
                    assertThat(found.getNameAr()).isEqualTo("البرغر");
                    assertThat(found.getStatus()).isEqualTo(ProductCategoryStatus.ACTIVE);
                });
    }

    @Test
    void excludesSoftDeletedCategoriesFromAccessibleQueries() {
        UUID companyId = insertCompany("DELETE-CO");
        ProductCategory category = repository.save(
                new ProductCategory(companyId, "Seasonal", "موسمي"));
        entityManager.flush();
        category.markDeleted(category.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findAccessibleById(category.getId())).isEmpty();
        assertThat(repository.searchAccessible(companyId, null, null)).isEmpty();
    }

    private UUID insertCompany(String codePrefix) {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO ikal_companies (
                            name_en, name_ar, code, country_code, timezone, default_currency, status
                        ) VALUES (
                            'Product Test Co', 'شركة اختبار المنتجات', :code,
                            'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("code", codePrefix + "-" + System.nanoTime())
                .getSingleResult();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
