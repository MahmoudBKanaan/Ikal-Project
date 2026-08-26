package com.ikal.ops.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.domain.ProductType;
import com.ikal.ops.product.dto.CreateProductRequest;
import com.ikal.ops.product.dto.CreateProductVariantRequest;
import com.ikal.ops.product.repository.AllergenRepository;
import com.ikal.ops.product.repository.ProductAllergenRepository;
import com.ikal.ops.product.repository.ProductCategoryRepository;
import com.ikal.ops.product.repository.ProductRepository;
import com.ikal.ops.product.repository.ProductVariantRepository;
import com.ikal.ops.product.repository.RecipeLineRepository;
import com.ikal.ops.product.repository.RecipeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductAdminServiceTest {
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private PermissionService permissionService;
    @Mock private ProductCategoryRepository categories;
    @Mock private ProductRepository products;
    @Mock private ProductVariantRepository variants;
    @Mock private AllergenRepository allergens;
    @Mock private ProductAllergenRepository productAllergens;
    @Mock private RecipeRepository recipes;
    @Mock private RecipeLineRepository recipeLines;

    private UUID companyId;
    private ProductAdminService service;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                UUID.randomUUID(), companyId, "admin", Set.of("product.manage", "product.read"), Set.of()));
        service = new ProductAdminService(
                currentUserResolver, permissionService, categories, products, variants,
                allergens, productAllergens, recipes, recipeLines);
    }

    @Test
    void listsOnlyCompanyProducts() {
        Product product = new Product(companyId, null, "Patty", "قرص", ProductType.FINISHED_GOOD, "PCS");
        when(products.searchAccessible(companyId, null, null, null, null)).thenReturn(List.of(product));

        assertThat(service.listProducts(null, null, null))
                .singleElement()
                .satisfies(item -> assertThat(item.nameEn()).isEqualTo("Patty"));
        verify(permissionService).require(
                any(CurrentUser.class), eq("product.read"), eq(RequiredScope.ikalCompany(companyId)));
    }

    @Test
    void rejectsProductCreateOutsideCompany() {
        assertThatThrownBy(() -> service.createProduct(new CreateProductRequest(
                        UUID.randomUUID(), null, "Patty", "قرص", null, null,
                        ProductType.FINISHED_GOOD, "pcs")))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(products, never()).save(any());
    }

    @Test
    void rejectsDuplicateVariantSku() {
        UUID productId = UUID.randomUUID();
        Product product = new Product(companyId, null, "Patty", "قرص", ProductType.FINISHED_GOOD, "PCS");
        when(products.findAccessibleById(productId)).thenReturn(Optional.of(product));
        when(variants.existsAccessibleSku("PATTY-LG", null)).thenReturn(true);

        assertThatThrownBy(() -> service.createVariant(
                        productId, new CreateProductVariantRequest("Large", "كبير", "patty-lg", null, "pcs")))
                .isInstanceOf(BusinessRuleException.class);
        verify(variants, never()).save(any());
    }
}
