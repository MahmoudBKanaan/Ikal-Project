package com.ikal.ops.product.service;

import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.product.domain.Allergen;
import com.ikal.ops.product.domain.AllergenStatus;
import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.domain.ProductAllergen;
import com.ikal.ops.product.domain.ProductCategory;
import com.ikal.ops.product.domain.ProductCategoryStatus;
import com.ikal.ops.product.domain.ProductStatus;
import com.ikal.ops.product.domain.ProductType;
import com.ikal.ops.product.domain.ProductVariant;
import com.ikal.ops.product.domain.Recipe;
import com.ikal.ops.product.domain.RecipeLine;
import com.ikal.ops.product.dto.AllergenResponse;
import com.ikal.ops.product.dto.CreateProductCategoryRequest;
import com.ikal.ops.product.dto.CreateProductRequest;
import com.ikal.ops.product.dto.CreateProductVariantRequest;
import com.ikal.ops.product.dto.CreateRecipeRequest;
import com.ikal.ops.product.dto.ProductAllergenResponse;
import com.ikal.ops.product.dto.ProductCategoryResponse;
import com.ikal.ops.product.dto.ProductResponse;
import com.ikal.ops.product.dto.ProductVariantResponse;
import com.ikal.ops.product.dto.RecipeLineResponse;
import com.ikal.ops.product.dto.RecipeResponse;
import com.ikal.ops.product.dto.ReplaceProductAllergensRequest;
import com.ikal.ops.product.dto.UpdateProductCategoryRequest;
import com.ikal.ops.product.dto.UpdateProductRequest;
import com.ikal.ops.product.dto.UpdateProductVariantRequest;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class ProductAdminService {
    private static final String READ = "product.read";
    private static final String MANAGE = "product.manage";

    private final CurrentUserResolver currentUserResolver;
    private final PermissionService permissionService;
    private final ProductCategoryRepository categories;
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final AllergenRepository allergens;
    private final ProductAllergenRepository productAllergens;
    private final RecipeRepository recipes;
    private final RecipeLineRepository recipeLines;

    public ProductAdminService(
            CurrentUserResolver currentUserResolver,
            PermissionService permissionService,
            ProductCategoryRepository categories,
            ProductRepository products,
            ProductVariantRepository variants,
            AllergenRepository allergens,
            ProductAllergenRepository productAllergens,
            RecipeRepository recipes,
            RecipeLineRepository recipeLines) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.categories = Objects.requireNonNull(categories);
        this.products = Objects.requireNonNull(products);
        this.variants = Objects.requireNonNull(variants);
        this.allergens = Objects.requireNonNull(allergens);
        this.productAllergens = Objects.requireNonNull(productAllergens);
        this.recipes = Objects.requireNonNull(recipes);
        this.recipeLines = Objects.requireNonNull(recipeLines);
    }

    public List<ProductCategoryResponse> listCategories(String query) {
        CurrentUser actor = require(READ);
        String normalized = StringUtils.hasText(query) ? query.trim() : null;
        return categories.searchAccessible(actor.ikalCompanyId(), null, normalized).stream()
                .map(ProductAdminService::toCategory)
                .toList();
    }

    @Transactional
    public ProductCategoryResponse createCategory(CreateProductCategoryRequest request) {
        CurrentUser actor = require(MANAGE);
        if (!actor.ikalCompanyId().equals(request.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("product category");
        }
        UUID parentId = request.parentId();
        if (parentId != null) {
            accessibleCategory(parentId, actor.ikalCompanyId());
        }
        ProductCategory saved = categories.save(new ProductCategory(
                actor.ikalCompanyId(), request.nameEn(), request.nameAr(), parentId));
        return toCategory(saved);
    }

    @Transactional
    public ProductCategoryResponse updateCategory(UUID id, UpdateProductCategoryRequest request) {
        CurrentUser actor = require(MANAGE);
        ProductCategory category = accessibleCategory(id, actor.ikalCompanyId());
        category.rename(request.nameEn(), request.nameAr());
        if (request.parentId() != null || category.getParentId() != null) {
            UUID parentId = request.parentId();
            if (parentId != null) {
                rejectCategoryCycle(id, parentId, actor.ikalCompanyId());
            }
            category.reparent(parentId);
        }
        if (StringUtils.hasText(request.status())) {
            ProductCategoryStatus status = ProductCategoryStatus.valueOf(request.status().trim());
            if (status == ProductCategoryStatus.ACTIVE) {
                category.activate();
            } else {
                category.deactivate("updated");
            }
        }
        return toCategory(categories.save(category));
    }

    public List<ProductResponse> listProducts(String query, UUID categoryId, ProductType productType) {
        CurrentUser actor = require(READ);
        String normalized = StringUtils.hasText(query) ? query.trim() : null;
        return products.searchAccessible(actor.ikalCompanyId(), categoryId, productType, null, normalized)
                .stream()
                .map(ProductAdminService::toProduct)
                .toList();
    }

    public ProductResponse getProduct(UUID id) {
        CurrentUser actor = require(READ);
        return toProduct(accessibleProduct(id, actor.ikalCompanyId()));
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        CurrentUser actor = require(MANAGE);
        if (!actor.ikalCompanyId().equals(request.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("product");
        }
        if (request.productCategoryId() != null) {
            accessibleCategory(request.productCategoryId(), actor.ikalCompanyId());
        }
        Product product = new Product(
                actor.ikalCompanyId(),
                request.productCategoryId(),
                request.nameEn(),
                request.nameAr(),
                request.productType(),
                request.baseUnit());
        product.updateDescription(request.descriptionEn(), request.descriptionAr());
        return toProduct(products.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(UUID id, UpdateProductRequest request) {
        CurrentUser actor = require(MANAGE);
        Product product = accessibleProduct(id, actor.ikalCompanyId());
        product.rename(request.nameEn(), request.nameAr());
        product.updateDescription(request.descriptionEn(), request.descriptionAr());
        if (Boolean.TRUE.equals(request.clearCategory())) {
            product.clearCategory();
        } else if (request.productCategoryId() != null) {
            accessibleCategory(request.productCategoryId(), actor.ikalCompanyId());
            product.assignCategory(request.productCategoryId());
        }
        if (request.productType() != null) {
            product.changeProductType(request.productType());
        }
        if (StringUtils.hasText(request.baseUnit())) {
            product.changeBaseUnit(request.baseUnit());
        }
        if (StringUtils.hasText(request.status())) {
            ProductStatus status = ProductStatus.valueOf(request.status().trim());
            product.changeStatus(status, request.statusReason());
        }
        return toProduct(products.save(product));
    }

    @Transactional
    public ProductVariantResponse createVariant(UUID productId, CreateProductVariantRequest request) {
        CurrentUser actor = require(MANAGE);
        Product product = accessibleProduct(productId, actor.ikalCompanyId());
        String sku = request.sku().trim().toUpperCase(Locale.ROOT);
        if (variants.existsAccessibleSku(sku, null)) {
            throw BusinessRuleException.duplicateCode();
        }
        ProductVariant variant = new ProductVariant(product.getId(), request.nameEn(), request.nameAr(), sku);
        variant.updateIdentity(request.barcode(), request.unit());
        return toVariant(variants.save(variant));
    }

    @Transactional
    public ProductVariantResponse updateVariant(
            UUID productId, UUID variantId, UpdateProductVariantRequest request) {
        CurrentUser actor = require(MANAGE);
        accessibleProduct(productId, actor.ikalCompanyId());
        ProductVariant variant = variants.findAccessibleById(variantId)
                .filter(item -> productId.equals(item.getProductId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("product variant"));
        variant.rename(request.nameEn(), request.nameAr());
        if (StringUtils.hasText(request.sku())) {
            String sku = request.sku().trim().toUpperCase(Locale.ROOT);
            if (variants.existsAccessibleSku(sku, variantId)) {
                throw BusinessRuleException.duplicateCode();
            }
            variant.changeSku(sku);
        }
        variant.updateIdentity(request.barcode(), request.unit());
        if (StringUtils.hasText(request.status())) {
            variant.changeStatus(
                    com.ikal.ops.product.domain.ProductVariantStatus.valueOf(request.status().trim()),
                    request.statusReason());
        }
        return toVariant(variants.save(variant));
    }

    public List<ProductVariantResponse> listVariants(UUID productId, String query) {
        CurrentUser actor = require(READ);
        accessibleProduct(productId, actor.ikalCompanyId());
        return variants.searchAccessible(
                        productId,
                        com.ikal.ops.product.domain.ProductVariantStatus.ACTIVE,
                        StringUtils.hasText(query) ? query.trim() : null)
                .stream()
                .map(ProductAdminService::toVariant)
                .toList();
    }

    public List<ProductAllergenResponse> listProductAllergens(UUID productId) {
        CurrentUser actor = require(READ);
        accessibleProduct(productId, actor.ikalCompanyId());
        return productAllergens.findAccessibleByProductId(productId).stream()
                .map(ProductAdminService::toProductAllergen)
                .toList();
    }

    public List<AllergenResponse> listAllergens() {
        require(READ);
        return allergens.searchAccessible().stream()
                .filter(item -> item.getStatus() == AllergenStatus.ACTIVE)
                .map(ProductAdminService::toAllergen)
                .toList();
    }

    @Transactional
    public List<ProductAllergenResponse> replaceAllergens(UUID productId, ReplaceProductAllergensRequest request) {
        CurrentUser actor = require(MANAGE);
        Product product = accessibleProduct(productId, actor.ikalCompanyId());
        productAllergens.deleteByProductId(product.getId());
        for (ReplaceProductAllergensRequest.Assignment assignment : request.items()) {
            Allergen allergen = allergens.findById(assignment.allergenId())
                    .filter(item -> item.getDeletedAt() == null)
                    .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("allergen"));
            if (assignment.productVariantId() != null) {
                variants.findAccessibleById(assignment.productVariantId())
                        .filter(item -> product.getId().equals(item.getProductId()))
                        .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("product variant"));
            }
            productAllergens.save(new ProductAllergen(
                    product.getId(),
                    assignment.productVariantId(),
                    allergen.getId(),
                    assignment.presenceType()));
        }
        return productAllergens.findAccessibleByProductId(product.getId()).stream()
                .map(ProductAdminService::toProductAllergen)
                .toList();
    }

    public List<RecipeResponse> listRecipes(UUID productId) {
        CurrentUser actor = require(READ);
        accessibleProduct(productId, actor.ikalCompanyId());
        return recipes.findAccessibleByProductId(productId).stream()
                .map(this::toRecipe)
                .toList();
    }

    @Transactional
    public RecipeResponse createRecipe(UUID productId, CreateRecipeRequest request) {
        CurrentUser actor = require(MANAGE);
        Product product = accessibleProduct(productId, actor.ikalCompanyId());
        ProductVariant variant = variants.findAccessibleById(request.productVariantId())
                .filter(item -> product.getId().equals(item.getProductId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("product variant"));
        int nextVersion = recipes.findMaxVersion(variant.getId()).orElse(0) + 1;
        Recipe recipe = recipes.save(new Recipe(
                product.getId(),
                variant.getId(),
                request.yieldQuantity(),
                request.yieldUnit(),
                nextVersion));
        for (CreateRecipeRequest.Line line : request.lines()) {
            recipeLines.save(new RecipeLine(
                    recipe.getId(), line.inventoryItemId(), line.quantity(), line.unit()));
        }
        return toRecipe(recipe);
    }

    private CurrentUser require(String permission) {
        CurrentUser actor = currentUserResolver.currentUser();
        permissionService.require(actor, permission, RequiredScope.ikalCompany(actor.ikalCompanyId()));
        return actor;
    }

    private Product accessibleProduct(UUID id, UUID companyId) {
        return products.findAccessibleById(id)
                .filter(item -> item.belongsToIkalCompany(companyId))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("product"));
    }

    private ProductCategory accessibleCategory(UUID id, UUID companyId) {
        return categories.findAccessibleById(id)
                .filter(item -> item.belongsToIkalCompany(companyId))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("product category"));
    }

    private void rejectCategoryCycle(UUID categoryId, UUID parentId, UUID companyId) {
        if (categoryId.equals(parentId)) {
            throw BusinessRuleException.forMessageKey("business.hierarchy.cycle");
        }
        UUID cursor = parentId;
        Set<UUID> seen = new HashSet<>();
        while (cursor != null && seen.add(cursor)) {
            if (cursor.equals(categoryId)) {
                throw BusinessRuleException.forMessageKey("business.hierarchy.cycle");
            }
            cursor = accessibleCategory(cursor, companyId).getParentId();
        }
    }

    private RecipeResponse toRecipe(Recipe recipe) {
        List<RecipeLineResponse> lines = recipeLines.findAccessibleByRecipeId(recipe.getId()).stream()
                .map(line -> new RecipeLineResponse(
                        line.getId(), line.getInventoryItemId(), line.getQuantity(), line.getUnit()))
                .toList();
        return new RecipeResponse(
                recipe.getId(),
                recipe.getProductId(),
                recipe.getProductVariantId(),
                recipe.getYieldQuantity(),
                recipe.getYieldUnit(),
                recipe.getRecipeVersion(),
                recipe.getStatus(),
                lines);
    }

    private static ProductCategoryResponse toCategory(ProductCategory category) {
        return new ProductCategoryResponse(
                category.getId(),
                category.getIkalCompanyId(),
                category.getParentId(),
                category.getNameEn(),
                category.getNameAr(),
                category.getStatus());
    }

    private static ProductResponse toProduct(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getIkalCompanyId(),
                product.getProductCategoryId(),
                product.getNameEn(),
                product.getNameAr(),
                product.getDescriptionEn(),
                product.getDescriptionAr(),
                product.getProductType(),
                product.getBaseUnit(),
                product.getStatus());
    }

    private static ProductVariantResponse toVariant(ProductVariant variant) {
        return new ProductVariantResponse(
                variant.getId(),
                variant.getProductId(),
                variant.getNameEn(),
                variant.getNameAr(),
                variant.getSku(),
                variant.getBarcode(),
                variant.getUnit(),
                variant.getStatus());
    }

    private static AllergenResponse toAllergen(Allergen allergen) {
        return new AllergenResponse(
                allergen.getId(),
                allergen.getCode(),
                allergen.getNameEn(),
                allergen.getNameAr(),
                allergen.getStatus());
    }

    private static ProductAllergenResponse toProductAllergen(ProductAllergen assignment) {
        return new ProductAllergenResponse(
                assignment.getId(),
                assignment.getProductId(),
                assignment.getProductVariantId(),
                assignment.getAllergenId(),
                assignment.getPresenceType());
    }
}
