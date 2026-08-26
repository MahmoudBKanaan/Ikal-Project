package com.ikal.ops.menu.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.dto.ClarifyMenuItemsCommand;
import com.ikal.ops.menu.dto.CreateMenuItemCommand;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.MenuItemSearchQuery;
import com.ikal.ops.menu.dto.PublicMenuItemDetailResponse;
import com.ikal.ops.menu.dto.PublicMenuItemResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemCommand;
import com.ikal.ops.menu.service.MenuItemAdminService;
import com.ikal.ops.menu.service.MenuItemManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@ExtendWith(MockitoExtension.class)
class MenuItemAdminControllerTest {
    @Mock private MenuItemAdminService adminService;
    @Mock private MenuItemManagementService items;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "menu-admin",
                Set.of("menu.read", "menu.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new MenuItemAdminController(adminService, items))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void getsMenuItemsThroughRequestedManagementRoute() throws Exception {
        UUID brandId = UUID.randomUUID();
        UUID menuId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/menu/items")
                        .param("brandId", brandId.toString())
                        .param("menuId", menuId.toString())
                        .param("status", "ACTIVE")
                        .param("query", "Burger"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<MenuItemSearchQuery> query =
                ArgumentCaptor.forClass(MenuItemSearchQuery.class);
        verify(items).searchItems(query.capture(), eq(currentUser));
        org.assertj.core.api.Assertions.assertThat(query.getValue().brandId()).isEqualTo(brandId);
        org.assertj.core.api.Assertions.assertThat(query.getValue().menuId()).isEqualTo(menuId);
        org.assertj.core.api.Assertions.assertThat(query.getValue().query()).isEqualTo("Burger");
    }

    @Test
    void acceptsArabicMenuSearchQueryWithoutTransliterationOrEncodingLoss() throws Exception {
        UUID brandId = UUID.randomUUID();
        UUID menuId = UUID.randomUUID();
        String arabicQuery = "إِدَام الـدَّجَاج";

        mockMvc.perform(get("/api/v1/menu/items")
                        .param("brandId", brandId.toString())
                        .param("menuId", menuId.toString())
                        .param("status", "ACTIVE")
                        .param("query", arabicQuery)
                        .characterEncoding("UTF-8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<MenuItemSearchQuery> query =
                ArgumentCaptor.forClass(MenuItemSearchQuery.class);
        verify(items).searchItems(query.capture(), eq(currentUser));
        org.assertj.core.api.Assertions.assertThat(query.getValue().query())
                .isEqualTo(arabicQuery);
    }

    @Test
    void createsMenuItemThroughRequestedManagementRoute() throws Exception {
        UUID brandId = UUID.randomUUID();
        UUID menuId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menu/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brandId":"%s",
                                  "menuId":"%s",
                                  "menuCategoryId":"%s",
                                  "displayNameEn":"Premium Burger",
                                  "displayNameAr":"\u0628\u0631\u063a\u0631 \u0641\u0627\u062e\u0631",
                                  "descriptionEn":"Premium presentation",
                                  "descriptionAr":"\u062a\u0642\u062f\u064a\u0645 \u0641\u0627\u062e\u0631",
                                  "imageFileId":"menu/luqma/premium.webp",
                                  "estimatedPrepMinutes":12,
                                  "caloriesKcal":640
                                }
                                """.formatted(brandId, menuId, categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<CreateMenuItemCommand> command =
                ArgumentCaptor.forClass(CreateMenuItemCommand.class);
        verify(items).createItem(command.capture(), eq(currentUser));
        org.assertj.core.api.Assertions.assertThat(command.getValue().brandId()).isEqualTo(brandId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().displayNameEn())
                .isEqualTo("Premium Burger");
        org.assertj.core.api.Assertions.assertThat(command.getValue().caloriesKcal())
                .isEqualTo(640);
    }

    @Test
    void getsMenuItemByIdThroughRequestedManagementRoute() throws Exception {
        UUID itemId = UUID.randomUUID();
        when(items.getItem(itemId, currentUser)).thenReturn(new MenuItemResponse(
                itemId,
                currentUser.ikalCompanyId(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                "Premium Burger",
                "\u0628\u0631\u063a\u0631 \u0641\u0627\u062e\u0631",
                "Premium presentation",
                "\u062a\u0642\u062f\u064a\u0645 \u0641\u0627\u062e\u0631",
                "menu/luqma/premium.webp",
                12,
                null,
                MenuItemStatus.ACTIVE));

        mockMvc.perform(get("/api/v1/menu/items/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.displayNameEn").value("Premium Burger"))
                .andExpect(jsonPath("$.data.displayNameAr").value("\u0628\u0631\u063a\u0631 \u0641\u0627\u062e\u0631"))
                .andExpect(jsonPath("$.data.descriptionEn").value("Premium presentation"))
                .andExpect(jsonPath("$.data.descriptionAr").value("\u062a\u0642\u062f\u064a\u0645 \u0641\u0627\u062e\u0631"));

        verify(items).getItem(itemId, currentUser);
    }

    @Test
    void previewsTheServerOwnedPublicProjectionThroughTheProtectedRoute() throws Exception {
        UUID itemId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(items.previewItem(itemId, "en", currentUser)).thenReturn(
                new PublicMenuItemDetailResponse(
                        new PublicMenuItemResponse(
                                itemId, brandId, UUID.randomUUID(), UUID.randomUUID(),
                                "Draft Burger", "برغر مسودة", "Draft Burger",
                                "Server projection", "معاينة الخادم", "Server projection",
                                null, null, 12, null),
                        java.util.List.of(), java.util.List.of(), java.util.List.of(),
                        java.util.List.of(), java.util.List.of(), java.util.List.of()));

        mockMvc.perform(get("/api/v1/menu/items/{id}/preview", itemId)
                        .header("Accept-Language", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.item.displayName").value("Draft Burger"))
                .andExpect(jsonPath("$.data.item.displayDescription")
                        .value("Server projection"));

        verify(items).previewItem(itemId, "en", currentUser);
    }

    @Test
    void updatesMenuItemThroughRequestedPatchRoute() throws Exception {
        UUID itemId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        mockMvc.perform(patch("/api/v1/menu/items/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "menuCategoryId":"%s",
                                  "clearProduct":true,
                                  "displayNameEn":"Updated Premium Burger",
                                  "displayNameAr":"\u0628\u0631\u063a\u0631 \u0641\u0627\u062e\u0631 \u0645\u062d\u062f\u062b",
                                  "descriptionEn":"Updated presentation",
                                  "descriptionAr":"\u062a\u0642\u062f\u064a\u0645 \u0645\u062d\u062f\u062b",
                                  "imageFileId":"menu/luqma/updated.webp",
                                  "estimatedPrepMinutes":14,
                                  "caloriesKcal":525,
                                  "preparationStation":"GRILL",
                                  "version":3
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<UpdateMenuItemCommand> command =
                ArgumentCaptor.forClass(UpdateMenuItemCommand.class);
        verify(items).updateItem(eq(itemId), command.capture(), eq(currentUser));
        org.assertj.core.api.Assertions.assertThat(command.getValue().menuCategoryId())
                .isEqualTo(categoryId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().clearProduct()).isTrue();
        org.assertj.core.api.Assertions.assertThat(command.getValue().displayNameEn())
                .isEqualTo("Updated Premium Burger");
        org.assertj.core.api.Assertions.assertThat(command.getValue().caloriesKcal())
                .isEqualTo(525);
    }

    @Test
    void activatesMenuItemThroughRequestedRoute() throws Exception {
        UUID itemId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menu/items/{id}/activate", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(items).activateItem(itemId, currentUser);
    }

    @Test
    void rejectsConflictingProductUpdateRequest() throws Exception {
        mockMvc.perform(patch("/api/v1/menu/items/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "menuCategoryId":"%s",
                                  "productId":"%s",
                                  "clearProduct":true,
                                  "displayNameEn":"Item",
                                  "displayNameAr":"\u0639\u0646\u0635\u0631",
                                  "descriptionEn":"Description",
                                  "descriptionAr":"\u0648\u0635\u0641",
                                  "estimatedPrepMinutes":1
                                }
                                """.formatted(UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidMenuItemCreationRequest() throws Exception {
        mockMvc.perform(post("/api/v1/menu/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void acceptsDuplicateAliasAndSeparateSkuClarifications() throws Exception {
        UUID sourceId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UUID sourceVariantId = UUID.randomUUID();
        UUID targetVariantId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menu/items/{id}/clarifications", sourceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetMenuItemId":"%s",
                                  "sourceProductVariantId":"%s",
                                  "targetProductVariantId":"%s",
                                  "clarificationType":"SEPARATE_SKU",
                                  "reason":"Different recipe and SKU"
                                }
                                """.formatted(targetId, sourceVariantId, targetVariantId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<ClarifyMenuItemsCommand> command =
                ArgumentCaptor.forClass(ClarifyMenuItemsCommand.class);
        verify(adminService).clarify(eq(sourceId), command.capture(), eq(currentUser));
        org.assertj.core.api.Assertions.assertThat(command.getValue().targetMenuItemId())
                .isEqualTo(targetId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().clarificationType().name())
                .isEqualTo("SEPARATE_SKU");
    }

    @Test
    void deactivatesMenuItemWithReason() throws Exception {
        UUID itemId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menu/items/{id}/deactivate", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Duplicate item retired\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(adminService).markInactive(itemId, "Duplicate item retired", currentUser);
    }

    @Test
    void rejectsInvalidClarificationRequest() throws Exception {
        mockMvc.perform(post("/api/v1/menu/items/{id}/clarifications", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clarificationType\":\"DUPLICATE\",\"reason\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void everyAdminEndpointDeclaresReadOrManageAuthority() {
        for (Method method : MenuItemAdminController.class.getDeclaredMethods()) {
            if (method.isSynthetic()) {
                continue;
            }
            PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);
            org.assertj.core.api.Assertions.assertThat(authorization)
                    .as(method.getName())
                    .isNotNull();
            if (method.isAnnotationPresent(GetMapping.class)) {
                org.assertj.core.api.Assertions.assertThat(authorization.value())
                        .isEqualTo(method.getName().equals("previewMenuItem")
                                ? "hasAuthority('menu.manage')"
                                : "hasAuthority('menu.read')");
            } else if (method.isAnnotationPresent(PostMapping.class)
                    || method.isAnnotationPresent(org.springframework.web.bind.annotation.PatchMapping.class)) {
                org.assertj.core.api.Assertions.assertThat(authorization.value())
                        .isEqualTo("hasAuthority('menu.manage')");
            }
        }
    }
}
