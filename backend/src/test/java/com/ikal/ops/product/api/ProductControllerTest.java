package com.ikal.ops.product.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.product.domain.AllergenPresenceType;
import com.ikal.ops.product.domain.AllergenStatus;
import com.ikal.ops.product.domain.ProductStatus;
import com.ikal.ops.product.domain.ProductType;
import com.ikal.ops.product.domain.ProductVariantStatus;
import com.ikal.ops.product.dto.AllergenResponse;
import com.ikal.ops.product.dto.CreateProductRequest;
import com.ikal.ops.product.dto.CreateProductVariantRequest;
import com.ikal.ops.product.dto.CreateRecipeRequest;
import com.ikal.ops.product.dto.ProductResponse;
import com.ikal.ops.product.dto.ProductAllergenResponse;
import com.ikal.ops.product.dto.ProductVariantResponse;
import com.ikal.ops.product.dto.RecipeResponse;
import com.ikal.ops.product.dto.ReplaceProductAllergensRequest;
import com.ikal.ops.product.service.ProductAdminService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {
    @Mock private ProductAdminService products;
    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProductController(products)).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void listsAndCreatesProductsOnCanonicalPaths() throws Exception {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        ProductResponse product = new ProductResponse(
                id, companyId, null, "Patty", "قرص", null, null,
                ProductType.FINISHED_GOOD, "PCS", ProductStatus.ACTIVE);
        when(products.listProducts(null, null, null)).thenReturn(List.of(product));
        when(products.createProduct(any(CreateProductRequest.class))).thenReturn(product);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data[0].nameEn").value("Patty"));
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProductRequest(
                                companyId, null, "Patty", "قرص", null, null,
                                ProductType.FINISHED_GOOD, "pcs"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(id.toString()));
        verify(products).createProduct(any(CreateProductRequest.class));
    }

    @Test
    void listsAllergensAndReplacesProductAllergens() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID allergenId = UUID.randomUUID();
        when(products.listAllergens()).thenReturn(List.of(new AllergenResponse(
                allergenId, "MILK", "Milk", "الحليب", AllergenStatus.ACTIVE)));
        when(products.replaceAllergens(eq(productId), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/products/allergens"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("MILK"));
        mockMvc.perform(put("/api/v1/products/{id}/allergens", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReplaceProductAllergensRequest(
                                List.of(new ReplaceProductAllergensRequest.Assignment(
                                        allergenId, null, AllergenPresenceType.CONTAINS))))))
                .andExpect(status().isOk());
        verify(products).replaceAllergens(eq(productId), any());
    }

    @Test
    void createsVariantAndRecipeOnCanonicalNestedPaths() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        when(products.createVariant(eq(productId), any(CreateProductVariantRequest.class)))
                .thenReturn(new ProductVariantResponse(
                        variantId, productId, "Large", "كبير", "PATTY-LG", null, "PCS",
                        ProductVariantStatus.ACTIVE));

        mockMvc.perform(post("/api/v1/products/{id}/variants", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateProductVariantRequest("Large", "كبير", "patty-lg", null, "pcs"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sku").value("PATTY-LG"));
        mockMvc.perform(patch("/api/v1/products/{id}/variants/{variantId}", productId, variantId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nameEn\":\"Large\",\"nameAr\":\"كبير\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/products/{id}/recipes", productId))
                .andExpect(status().isOk());
        verify(products).createVariant(eq(productId), any());
    }

    @Test
    void listsAuthoritativeSkuAndAllergenAssignmentsOnCanonicalNestedPaths()
            throws Exception {
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();
        UUID allergenId = UUID.randomUUID();
        ProductVariantResponse variant = new ProductVariantResponse(
                variantId, productId, "Large", "كبير", "PATTY-LG", null, "PCS",
                ProductVariantStatus.ACTIVE);
        ProductAllergenResponse assignment = new ProductAllergenResponse(
                assignmentId, productId, variantId, allergenId,
                AllergenPresenceType.CONTAINS);
        when(products.listVariants(productId, null)).thenReturn(List.of(variant));
        when(products.listProductAllergens(productId)).thenReturn(List.of(assignment));

        mockMvc.perform(get("/api/v1/products/{id}/variants", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(variantId.toString()))
                .andExpect(jsonPath("$.data[0].sku").value("PATTY-LG"));
        mockMvc.perform(get("/api/v1/products/{id}/allergens", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].allergenId").value(allergenId.toString()))
                .andExpect(jsonPath("$.data[0].productVariantId")
                        .value(variantId.toString()));

        verify(products).listVariants(productId, null);
        verify(products).listProductAllergens(productId);
    }
}
