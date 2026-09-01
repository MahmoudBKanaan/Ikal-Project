package com.ikal.ops.menu.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.menu.dto.PublicBrandResponse;
import com.ikal.ops.menu.dto.PublicMenuCatalogResponse;
import com.ikal.ops.menu.dto.PublicMenuCategoryResponse;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.PublicMenuItemResponse;
import com.ikal.ops.menu.dto.PublicMenuResponse;
import com.ikal.ops.menu.dto.PublicOutletResponse;
import com.ikal.ops.menu.service.MenuPublicQueryService;
import com.ikal.ops.outlet.domain.OutletType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class PublicMenuControllerTest {
    @Mock private MenuPublicQueryService queries;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RequestContextHolder.clear();
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicMenuController(queries)).build();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.clear();
    }

    @Test
    void exposesPublicBrandCollectionWithoutInternalOwnershipFields() throws Exception {
        PublicBrandResponse brand = brand();
        when(queries.listBrands("en")).thenReturn(List.of(brand));

        mockMvc.perform(get("/api/v1/public/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].brandCode").value("LUQMA"))
                .andExpect(jsonPath("$.data[0].nameAr").value("\u0644\u0642\u0645\u0629"))
                .andExpect(jsonPath("$.data[0].displayName").value("Luqma"))
                .andExpect(jsonPath("$.data[0].ikalCompanyId").doesNotExist())
                .andExpect(jsonPath("$.data[0].legalEntityId").doesNotExist());
        verify(queries).listBrands("en");
    }

    @Test
    void exposesEnglishPublicBrandByCodeWithBilingualSourceFields() throws Exception {
        when(queries.getBrand("LUQMA", "en")).thenReturn(brand());

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}", "LUQMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.brandCode").value("LUQMA"))
                .andExpect(jsonPath("$.data.nameEn").value("Luqma"))
                .andExpect(jsonPath("$.data.nameAr").value("\u0644\u0642\u0645\u0629"))
                .andExpect(jsonPath("$.data.displayName").value("Luqma"))
                .andExpect(jsonPath("$.data.descriptionEn").value("Premium"))
                .andExpect(jsonPath("$.data.descriptionAr").value("\u0641\u0627\u062e\u0631"))
                .andExpect(jsonPath("$.data.displayDescription").value("Premium"))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        verify(queries).getBrand("LUQMA", "en");
    }

    @Test
    void exposesPublicBrandMenu() throws Exception {
        when(queries.getBrandMenu("LUQMA", "en"))
                .thenReturn(new PublicMenuCatalogResponse(brand(), List.of(), List.of(), List.of()));

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}/menu", "LUQMA"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=120, must-revalidate, public"))
                .andExpect(header().string("Vary", "Accept-Language"))
                .andExpect(header().exists("ETag"))
                .andExpect(jsonPath("$.data.brand.brandCode").value("LUQMA"))
                .andExpect(jsonPath("$.data.menus").isArray())
                .andExpect(jsonPath("$.data.categories").isArray())
                .andExpect(jsonPath("$.data.items").isArray());
        verify(queries).getBrandMenu("LUQMA", "en");
    }

    @Test
    void forwardsRequestedSalesChannelAndReturnsItsResolvedIdentity() throws Exception {
        UUID channelId = UUID.randomUUID();
        when(queries.getBrandMenu("LUQMA", "IKAL_APP", "en"))
                .thenReturn(new PublicMenuCatalogResponse(
                        brand(), List.of(), List.of(), List.of(), List.of(), channelId));

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}/menu", "LUQMA")
                        .queryParam("salesChannelCode", "IKAL_APP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.salesChannelId").value(channelId.toString()));

        verify(queries).getBrandMenu("LUQMA", "IKAL_APP", "en");
    }

    @Test
    void returnsNotModifiedForMatchingCatalogEtag() throws Exception {
        PublicMenuCatalogResponse catalog =
                new PublicMenuCatalogResponse(brand(), List.of(), List.of(), List.of());
        when(queries.getBrandMenu("LUQMA", "en")).thenReturn(catalog);
        String etag = mockMvc.perform(get("/api/v1/public/brands/{brandCode}/menu", "LUQMA"))
                .andReturn().getResponse().getHeader("ETag");

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}/menu", "LUQMA")
                        .header("If-None-Match", etag))
                .andExpect(status().isNotModified())
                .andExpect(header().string("ETag", etag))
                .andExpect(header().string("Cache-Control", "max-age=120, must-revalidate, public"));
    }

    @Test
    void exposesAnonymousBrandOutletsWithoutInternalOwnershipFields() throws Exception {
        UUID outletId = UUID.randomUUID();
        when(queries.getBrandOutlets("LUQMA", "en")).thenReturn(List.of(new PublicOutletResponse(
                outletId, "Abha Branch", "فرع أبها", "Abha Branch",
                OutletType.PHYSICAL_BRANCH, "Abha", "King Fahd Road", "طريق الملك فهد",
                null, null, true)));

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}/outlets", "LUQMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(outletId.toString()))
                .andExpect(jsonPath("$.data[0].displayName").value("Abha Branch"))
                .andExpect(jsonPath("$.data[0].isDefault").value(true))
                .andExpect(jsonPath("$.data[0].ikalCompanyId").doesNotExist())
                .andExpect(jsonPath("$.data[0].brandId").doesNotExist());
        verify(queries).getBrandOutlets("LUQMA", "en");
    }

    @Test
    void exposesPublicMenuItemDetail() throws Exception {
        UUID itemId = UUID.randomUUID();
        when(queries.getMenuItem(itemId, "en")).thenReturn(new PublicMenuItemDetailResponse(
                null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        mockMvc.perform(get("/api/v1/public/menu-items/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.prices").isArray())
                .andExpect(jsonPath("$.data.modifierGroups").isArray())
                .andExpect(jsonPath("$.data.specifications").isArray());
        verify(queries).getMenuItem(itemId, "en");
    }

    @Test
    void passesResolvedArabicRequestLocaleToPublicQuery() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "ar-SA"));
        PublicBrandResponse arabic = new PublicBrandResponse(
                "LUQMA", "Luqma", "\u0644\u0642\u0645\u0629", "\u0644\u0642\u0645\u0629",
                BrandType.CLOUD, null, "Premium", "\u0641\u0627\u062e\u0631", "\u0641\u0627\u062e\u0631");
        when(queries.getBrand("LUQMA", "ar-sa")).thenReturn(arabic);

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}", "LUQMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nameEn").value("Luqma"))
                .andExpect(jsonPath("$.data.nameAr").value("\u0644\u0642\u0645\u0629"))
                .andExpect(jsonPath("$.data.displayName").value("\u0644\u0642\u0645\u0629"))
                .andExpect(jsonPath("$.data.descriptionEn").value("Premium"))
                .andExpect(jsonPath("$.data.descriptionAr").value("\u0641\u0627\u062e\u0631"))
                .andExpect(jsonPath("$.data.displayDescription").value("\u0641\u0627\u062e\u0631"))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
        verify(queries).getBrand("LUQMA", "ar-sa");
    }

    @Test
    void serializesLocalizedFieldsAcrossArabicPublicMenuCatalog() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "ar"));
        UUID brandId = UUID.randomUUID();
        PublicBrandResponse brand = new PublicBrandResponse(
                "LUQMA", "Luqma", "\u0644\u0642\u0645\u0629", "\u0644\u0642\u0645\u0629",
                BrandType.CLOUD, null, "Premium", "\u0641\u0627\u062e\u0631", "\u0641\u0627\u062e\u0631");
        PublicMenuResponse menu = new PublicMenuResponse(
                UUID.randomUUID(), brandId, "Main", "\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629", "\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629");
        PublicMenuCategoryResponse category = new PublicMenuCategoryResponse(
                UUID.randomUUID(), menu.id(), null, "Pastries", "\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a",
                "\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a", "/api/v1/public/menu-categories/category-id/icon?v=file-id", 1);
        PublicMenuItemResponse item = new PublicMenuItemResponse(
                UUID.randomUUID(), brandId, menu.id(), category.id(),
                "Cheese pastry", "\u0645\u0639\u062c\u0646\u0627\u062a \u0627\u0644\u062c\u0628\u0646\u0629",
                "\u0645\u0639\u062c\u0646\u0627\u062a \u0627\u0644\u062c\u0628\u0646\u0629", "Premium filling",
                "\u062d\u0634\u0648\u0629 \u0641\u0627\u062e\u0631\u0629", "\u062d\u0634\u0648\u0629 \u0641\u0627\u062e\u0631\u0629",
                null, 12, null);
        when(queries.getBrandMenu("LUQMA", "ar")).thenReturn(
                new PublicMenuCatalogResponse(
                        brand, List.of(menu), List.of(category), List.of(item)));

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}/menu", "LUQMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.brand.displayName").value("\u0644\u0642\u0645\u0629"))
                .andExpect(jsonPath("$.data.brand.displayDescription").value("\u0641\u0627\u062e\u0631"))
                .andExpect(jsonPath("$.data.menus[0].displayName").value("\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629"))
                .andExpect(jsonPath("$.data.categories[0].displayName").value("\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a"))
                .andExpect(jsonPath("$.data.categories[0].iconUrl").value("/api/v1/public/menu-categories/category-id/icon?v=file-id"))
                .andExpect(jsonPath("$.data.items[0].displayName").value("\u0645\u0639\u062c\u0646\u0627\u062a \u0627\u0644\u062c\u0628\u0646\u0629"))
                .andExpect(jsonPath("$.data.items[0].displayDescription").value("\u062d\u0634\u0648\u0629 \u0641\u0627\u062e\u0631\u0629"));
        verify(queries).getBrandMenu("LUQMA", "ar");
    }

    @Test
    void serializesLocalizedFieldsAcrossEnglishPublicMenuCatalog() throws Exception {
        UUID brandId = UUID.randomUUID();
        PublicBrandResponse brand = brand();
        PublicMenuResponse menu = new PublicMenuResponse(
                UUID.randomUUID(), brandId, "Main", "\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629", "Main");
        PublicMenuCategoryResponse category = new PublicMenuCategoryResponse(
                UUID.randomUUID(), menu.id(), null, "Pastries", "\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a",
                "Pastries", 1);
        PublicMenuItemResponse item = new PublicMenuItemResponse(
                UUID.randomUUID(), brandId, menu.id(), category.id(),
                "Cheese pastry", "\u0645\u0639\u062c\u0646\u0627\u062a \u0627\u0644\u062c\u0628\u0646\u0629",
                "Cheese pastry", "Premium filling", "\u062d\u0634\u0648\u0629 \u0641\u0627\u062e\u0631\u0629",
                "Premium filling", null, 12, null);
        when(queries.getBrandMenu("LUQMA", "en")).thenReturn(
                new PublicMenuCatalogResponse(
                        brand, List.of(menu), List.of(category), List.of(item)));

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}/menu", "LUQMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.menus[0].nameEn").value("Main"))
                .andExpect(jsonPath("$.data.menus[0].nameAr").value("\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629"))
                .andExpect(jsonPath("$.data.menus[0].displayName").value("Main"))
                .andExpect(jsonPath("$.data.categories[0].nameEn").value("Pastries"))
                .andExpect(jsonPath("$.data.categories[0].nameAr").value("\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a"))
                .andExpect(jsonPath("$.data.categories[0].displayName").value("Pastries"))
                .andExpect(jsonPath("$.data.items[0].displayNameEn").value("Cheese pastry"))
                .andExpect(jsonPath("$.data.items[0].displayNameAr").value("\u0645\u0639\u062c\u0646\u0627\u062a \u0627\u0644\u062c\u0628\u0646\u0629"))
                .andExpect(jsonPath("$.data.items[0].displayName").value("Cheese pastry"))
                .andExpect(jsonPath("$.data.items[0].descriptionEn").value("Premium filling"))
                .andExpect(jsonPath("$.data.items[0].descriptionAr").value("\u062d\u0634\u0648\u0629 \u0641\u0627\u062e\u0631\u0629"))
                .andExpect(jsonPath("$.data.items[0].displayDescription").value("Premium filling"))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
        verify(queries).getBrandMenu("LUQMA", "en");
    }

    private static PublicBrandResponse brand() {
        return new PublicBrandResponse(
                "LUQMA", "Luqma", "\u0644\u0642\u0645\u0629",
                "Luqma", BrandType.CLOUD, null, "Premium", "\u0641\u0627\u062e\u0631", "Premium");
    }
}
