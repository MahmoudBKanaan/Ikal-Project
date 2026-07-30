package com.ikal.ops.product.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.domain.ProductCategory;
import com.ikal.ops.product.domain.ProductStatus;
import com.ikal.ops.product.domain.ProductType;
import com.ikal.ops.product.domain.ProductVariant;
import com.ikal.ops.product.domain.ProductVariantStatus;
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
@EntityScan(basePackageClasses = {IkalCompany.class, ProductCategory.class, Product.class, ProductVariant.class})
@EnableJpaRepositories(basePackageClasses = {
        ProductCategoryRepository.class, ProductRepository.class, ProductVariantRepository.class
})
@ContextConfiguration(classes = ProductRepositoryTest.TestApplication.class)
class ProductRepositoryTest extends BaseIntegrationTest {

    private final ProductCategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final TestEntityManager entityManager;

    @Autowired
    ProductRepositoryTest(
            ProductCategoryRepository categoryRepository,
            ProductRepository productRepository,
            ProductVariantRepository variantRepository,
            TestEntityManager entityManager) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.entityManager = entityManager;
    }

    @Test
    void persistsAndSearchesProductByCompanyCategoryTypeStatusAndArabicName() {
        UUID companyId = insertCompany();
        ProductCategory category = categoryRepository.save(
                new ProductCategory(companyId, "Ingredients", "المكونات"));
        Product product = productRepository.save(new Product(
                companyId,
                category.getId(),
                "Beef Patty",
                "قرص لحم",
                ProductType.SEMI_FINISHED,
                "KG"));
        product.updateDescription(
                "Reusable beef patty",
                "\u0642\u0631\u0635 \u0644\u062d\u0645 \u0642\u0627\u0628\u0644 \u0644\u0644\u0627\u0633\u062a\u062e\u062f\u0627\u0645");
        productRepository.save(new Product(
                companyId, null, "Packaging Box", "علبة تغليف", ProductType.PACKAGING, "PIECE"));
        entityManager.flush();
        entityManager.clear();

        assertThat(productRepository.searchAccessible(
                        companyId,
                        category.getId(),
                        ProductType.SEMI_FINISHED,
                        ProductStatus.ACTIVE,
                        "لحم"))
                .extracting(Product::getId)
                .containsExactly(product.getId());
        assertThat(productRepository.findAccessibleById(product.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getProductCategoryId()).isEqualTo(category.getId());
                    assertThat(found.getDescriptionEn()).isEqualTo("Reusable beef patty");
                    assertThat(found.getDescriptionAr())
                            .isEqualTo("\u0642\u0631\u0635 \u0644\u062d\u0645 \u0642\u0627\u0628\u0644 \u0644\u0644\u0627\u0633\u062a\u062e\u062f\u0627\u0645");
                    assertThat(found.getBaseUnit()).isEqualTo("KG");
                    assertThat(found.getStatus()).isEqualTo(ProductStatus.ACTIVE);
                });
    }

    @Test
    void excludesSoftDeletedProductFromAccessibleQueries() {
        UUID companyId = insertCompany();
        Product product = productRepository.save(new Product(
                companyId, null, "Seasonal Sauce", "صلصة موسمية", ProductType.FINISHED_GOOD, "LITER"));
        entityManager.flush();
        product.markDeleted(product.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(productRepository.findAccessibleById(product.getId())).isEmpty();
        assertThat(productRepository.searchAccessible(companyId, null, null, null, null)).isEmpty();
    }

    @Test
    void keepsProductSearchCompanyScopedAndAppliesStatusFilter() {
        UUID companyId = insertCompany();
        UUID otherCompanyId = insertCompany();
        Product active = productRepository.save(new Product(
                companyId, null, "Shared Product", "\u0645\u0646\u062a\u062c \u0645\u0634\u062a\u0631\u0643",
                ProductType.FINISHED_GOOD, "PIECE"));
        Product inactive = productRepository.save(new Product(
                companyId, null, "Inactive Product", "\u0645\u0646\u062a\u062c \u063a\u064a\u0631 \u0646\u0634\u0637",
                ProductType.FINISHED_GOOD, "PIECE"));
        inactive.deactivate("Discontinued SKU");
        productRepository.save(inactive);
        productRepository.save(new Product(
                otherCompanyId, null, "Shared Product", "\u0645\u0646\u062a\u062c \u0645\u0634\u062a\u0631\u0643",
                ProductType.FINISHED_GOOD, "PIECE"));
        entityManager.flush();
        entityManager.clear();

        assertThat(productRepository.searchAccessible(
                        companyId, null, ProductType.FINISHED_GOOD,
                        ProductStatus.ACTIVE, "Shared"))
                .extracting(Product::getId)
                .containsExactly(active.getId());
        assertThat(productRepository.searchAccessible(
                        companyId, null, null, ProductStatus.INACTIVE, null))
                .extracting(Product::getId)
                .containsExactly(inactive.getId());
        assertThat(productRepository.searchAccessible(
                        otherCompanyId, null, null, ProductStatus.ACTIVE, "Shared"))
                .hasSize(1)
                .extracting(Product::getId)
                .doesNotContain(active.getId());
    }

    @Test
    void persistsProductWithoutOptionalCategoryAndSupportsLaterCategoryAssignment() {
        UUID companyId = insertCompany();
        Product product = productRepository.save(new Product(
                companyId, null, "Saudi Coffee", "\u0642\u0647\u0648\u0629 \u0633\u0639\u0648\u062f\u064a\u0629",
                ProductType.FINISHED_GOOD, "CUP"));
        entityManager.flush();
        entityManager.clear();

        Product uncategorized = productRepository.findAccessibleById(product.getId()).orElseThrow();
        assertThat(uncategorized.getProductCategoryId()).isNull();

        ProductCategory drinks = categoryRepository.save(
                new ProductCategory(companyId, "Drinks", "\u0627\u0644\u0645\u0634\u0631\u0648\u0628\u0627\u062a"));
        uncategorized.assignCategory(drinks.getId());
        productRepository.save(uncategorized);
        entityManager.flush();
        entityManager.clear();

        assertThat(productRepository.findAccessibleById(product.getId()))
                .get()
                .extracting(Product::getProductCategoryId)
                .isEqualTo(drinks.getId());
    }

    @Test
    void persistsAndSearchesVariantByProductStatusArabicNameAndSku() {
        UUID companyId = insertCompany();
        Product product = productRepository.save(new Product(
                companyId, null, "Beef Patty", "قرص لحم", ProductType.SEMI_FINISHED, "KG"));
        ProductVariant large = variantRepository.save(
                new ProductVariant(product.getId(), "Large", "كبير", "patty-lg"));
        variantRepository.save(new ProductVariant(product.getId(), "Small", "صغير", "PATTY-SM"));
        entityManager.flush();
        entityManager.clear();

        assertThat(variantRepository.searchAccessible(
                        product.getId(), ProductVariantStatus.ACTIVE, "كبير"))
                .extracting(ProductVariant::getId)
                .containsExactly(large.getId());
        assertThat(variantRepository.findAccessibleBySku("PATTY-LG"))
                .get()
                .satisfies(found -> {
                    assertThat(found.getProductId()).isEqualTo(product.getId());
                    assertThat(found.getNameAr()).isEqualTo("كبير");
                    assertThat(found.getStatus()).isEqualTo(ProductVariantStatus.ACTIVE);
                });
    }

    @Test
    void keepsSeparateProductRecordsWhenSkuOrOperationalIdentityDiffers() {
        UUID companyId = insertCompany();
        ProductCategory prepared = categoryRepository.save(new ProductCategory(
                companyId, "Prepared products", "Prepared products Arabic"));
        ProductCategory raw = categoryRepository.save(new ProductCategory(
                companyId, "Raw products", "Raw products Arabic"));
        Product preparedChicken = productRepository.save(new Product(
                companyId,
                prepared.getId(),
                "Chicken",
                "\u062f\u062c\u0627\u062c",
                ProductType.SEMI_FINISHED,
                "KG"));
        Product rawChicken = productRepository.save(new Product(
                companyId,
                raw.getId(),
                "Chicken",
                "\u062f\u062c\u0627\u062c",
                ProductType.RAW_MATERIAL,
                "KG"));
        ProductVariant preparedSku = variantRepository.save(new ProductVariant(
                preparedChicken.getId(),
                "Prepared chicken",
                "\u062f\u062c\u0627\u062c \u0645\u062c\u0647\u0632",
                "CHICKEN-PREP"));
        ProductVariant rawSku = variantRepository.save(new ProductVariant(
                rawChicken.getId(),
                "Raw chicken",
                "\u062f\u062c\u0627\u062c \u0646\u064a\u0621",
                "CHICKEN-RAW"));
        entityManager.flush();
        entityManager.clear();

        assertThat(preparedChicken.getId()).isNotEqualTo(rawChicken.getId());
        assertThat(productRepository.findAccessibleById(preparedChicken.getId()))
                .get()
                .satisfies(product -> {
                    assertThat(product.getNameEn()).isEqualTo("Chicken");
                    assertThat(product.getProductCategoryId()).isEqualTo(prepared.getId());
                    assertThat(product.getProductType()).isEqualTo(ProductType.SEMI_FINISHED);
                });
        assertThat(productRepository.findAccessibleById(rawChicken.getId()))
                .get()
                .satisfies(product -> {
                    assertThat(product.getNameEn()).isEqualTo("Chicken");
                    assertThat(product.getProductCategoryId()).isEqualTo(raw.getId());
                    assertThat(product.getProductType()).isEqualTo(ProductType.RAW_MATERIAL);
                });
        assertThat(variantRepository.findAccessibleBySku("CHICKEN-PREP"))
                .get()
                .extracting(ProductVariant::getProductId)
                .isEqualTo(preparedChicken.getId());
        assertThat(variantRepository.findAccessibleBySku("CHICKEN-RAW"))
                .get()
                .extracting(ProductVariant::getProductId)
                .isEqualTo(rawChicken.getId());
        assertThat(preparedSku.getId()).isNotEqualTo(rawSku.getId());
    }

    private UUID insertCompany() {
        return (UUID) entityManager.getEntityManager()
                .createNativeQuery("""
                        INSERT INTO ikal_companies (
                            name_en, name_ar, code, country_code, timezone, default_currency, status
                        ) VALUES (
                            'Product Test Co', 'شركة اختبار المنتجات', :code,
                            'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE'
                        ) RETURNING id
                        """)
                .setParameter("code", "PROD-" + System.nanoTime())
                .getSingleResult();
    }

    @SpringBootConfiguration
    static class TestApplication {
    }
}
