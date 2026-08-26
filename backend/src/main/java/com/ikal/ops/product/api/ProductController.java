package com.ikal.ops.product.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.product.domain.ProductType;
import com.ikal.ops.product.dto.AllergenResponse;
import com.ikal.ops.product.dto.CreateProductCategoryRequest;
import com.ikal.ops.product.dto.CreateProductRequest;
import com.ikal.ops.product.dto.CreateProductVariantRequest;
import com.ikal.ops.product.dto.CreateRecipeRequest;
import com.ikal.ops.product.dto.ProductAllergenResponse;
import com.ikal.ops.product.dto.ProductCategoryResponse;
import com.ikal.ops.product.dto.ProductResponse;
import com.ikal.ops.product.dto.ProductVariantResponse;
import com.ikal.ops.product.dto.RecipeResponse;
import com.ikal.ops.product.dto.ReplaceProductAllergensRequest;
import com.ikal.ops.product.dto.UpdateProductCategoryRequest;
import com.ikal.ops.product.dto.UpdateProductRequest;
import com.ikal.ops.product.dto.UpdateProductVariantRequest;
import com.ikal.ops.product.service.ProductAdminService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductAdminService products;

    public ProductController(ProductAdminService products) {
        this.products = products;
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAuthority('product.read')")
    public ApiResponse<List<ProductCategoryResponse>> listProductCategories(
            @RequestParam(required = false, name = "q") String query) {
        return success(products.listCategories(query));
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAuthority('product.manage')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductCategoryResponse> createProductCategory(
            @Valid @RequestBody CreateProductCategoryRequest request) {
        return success(products.createCategory(request));
    }

    @PatchMapping("/categories/{id}")
    @PreAuthorize("hasAuthority('product.manage')")
    public ApiResponse<ProductCategoryResponse> updateProductCategory(
            @PathVariable UUID id, @Valid @RequestBody UpdateProductCategoryRequest request) {
        return success(products.updateCategory(id, request));
    }

    @GetMapping("/allergens")
    @PreAuthorize("hasAuthority('product.read')")
    public ApiResponse<List<AllergenResponse>> listAllergens() {
        return success(products.listAllergens());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('product.read')")
    public ApiResponse<List<ProductResponse>> listProducts(
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) ProductType productType) {
        return success(products.listProducts(query, categoryId, productType));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('product.manage')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
        return success(products.createProduct(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('product.read')")
    public ApiResponse<ProductResponse> getProduct(@PathVariable UUID id) {
        return success(products.getProduct(id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('product.manage')")
    public ApiResponse<ProductResponse> updateProduct(
            @PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
        return success(products.updateProduct(id, request));
    }

    @PostMapping("/{id}/variants")
    @PreAuthorize("hasAuthority('product.manage')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductVariantResponse> createProductVariant(
            @PathVariable UUID id, @Valid @RequestBody CreateProductVariantRequest request) {
        return success(products.createVariant(id, request));
    }

    @PatchMapping("/{id}/variants/{variantId}")
    @PreAuthorize("hasAuthority('product.manage')")
    public ApiResponse<ProductVariantResponse> updateProductVariant(
            @PathVariable UUID id,
            @PathVariable UUID variantId,
            @Valid @RequestBody UpdateProductVariantRequest request) {
        return success(products.updateVariant(id, variantId, request));
    }

    @GetMapping("/{id}/variants")
    @PreAuthorize("hasAuthority('product.read')")
    public ApiResponse<List<ProductVariantResponse>> listProductVariants(
            @PathVariable UUID id,
            @RequestParam(required = false, name = "q") String query) {
        return success(products.listVariants(id, query));
    }

    @GetMapping("/{id}/allergens")
    @PreAuthorize("hasAuthority('product.read')")
    public ApiResponse<List<ProductAllergenResponse>> listProductAllergens(
            @PathVariable UUID id) {
        return success(products.listProductAllergens(id));
    }

    @PutMapping("/{id}/allergens")
    @PreAuthorize("hasAuthority('product.manage')")
    public ApiResponse<List<ProductAllergenResponse>> replaceProductAllergens(
            @PathVariable UUID id, @Valid @RequestBody ReplaceProductAllergensRequest request) {
        return success(products.replaceAllergens(id, request));
    }

    @GetMapping("/{id}/recipes")
    @PreAuthorize("hasAuthority('product.read')")
    public ApiResponse<List<RecipeResponse>> listProductRecipes(@PathVariable UUID id) {
        return success(products.listRecipes(id));
    }

    @PostMapping("/{id}/recipes")
    @PreAuthorize("hasAuthority('product.manage')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RecipeResponse> createProductRecipe(
            @PathVariable UUID id, @Valid @RequestBody CreateRecipeRequest request) {
        return success(products.createRecipe(id, request));
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
