package com.ikal.ops.menu.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.menu.dto.CreateMenuItemCommand;
import com.ikal.ops.menu.dto.CreateMenuCommand;
import com.ikal.ops.menu.dto.MenuItemSearchQuery;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemCommand;
import com.ikal.ops.menu.domain.MenuItemStatus;
import com.ikal.ops.menu.service.MenuItemManagementService;
import com.ikal.ops.menu.service.MenuManagementService;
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

@ExtendWith(MockitoExtension.class)
class MenuManagementControllerTest {
    @Mock private MenuManagementService menus;
    @Mock private MenuItemManagementService items;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "menu-admin",
                Set.of("menu.read", "menu.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new MenuManagementController(menus, items))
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
        verify(items).searchItems(query.capture(), eq(user));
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
        verify(items).searchItems(query.capture(), eq(user));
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
                                  "estimatedPrepMinutes":12
                                }
                                """.formatted(brandId, menuId, categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<CreateMenuItemCommand> command =
                ArgumentCaptor.forClass(CreateMenuItemCommand.class);
        verify(items).createItem(command.capture(), eq(user));
        org.assertj.core.api.Assertions.assertThat(command.getValue().brandId()).isEqualTo(brandId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().displayNameEn())
                .isEqualTo("Premium Burger");
    }

    @Test
    void getsMenuItemByIdThroughRequestedManagementRoute() throws Exception {
        UUID itemId = UUID.randomUUID();
        when(items.getItem(itemId, user)).thenReturn(new MenuItemResponse(
                itemId,
                user.ikalCompanyId(),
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

        verify(items).getItem(itemId, user);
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
                                  "preparationStation":"GRILL"
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<UpdateMenuItemCommand> command =
                ArgumentCaptor.forClass(UpdateMenuItemCommand.class);
        verify(items).updateItem(eq(itemId), command.capture(), eq(user));
        org.assertj.core.api.Assertions.assertThat(command.getValue().menuCategoryId())
                .isEqualTo(categoryId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().clearProduct()).isTrue();
        org.assertj.core.api.Assertions.assertThat(command.getValue().displayNameEn())
                .isEqualTo("Updated Premium Burger");
    }

    @Test
    void activatesMenuItemThroughRequestedRoute() throws Exception {
        UUID itemId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menu/items/{id}/activate", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(items).activateItem(itemId, user);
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
    void createsBilingualMenuThroughManagementController() throws Exception {
        UUID brandId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menu")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brandId":"%s",
                                  "nameEn":"Premium Menu",
                                  "nameAr":"\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631\u0629"
                                }
                                """.formatted(brandId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<CreateMenuCommand> command =
                ArgumentCaptor.forClass(CreateMenuCommand.class);
        verify(menus).createMenu(command.capture(), eq(user));
        org.assertj.core.api.Assertions.assertThat(command.getValue().brandId()).isEqualTo(brandId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().nameAr())
                .isEqualTo("\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631\u0629");
    }

    @Test
    void rejectsInvalidMenuItemCreationRequest() throws Exception {
        mockMvc.perform(post("/api/v1/menu/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void everyManagementEndpointDeclaresReadOrManageAuthority() {
        for (Method method : MenuManagementController.class.getDeclaredMethods()) {
            if (method.isSynthetic()) {
                continue;
            }
            PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);
            org.assertj.core.api.Assertions.assertThat(authorization)
                    .as(method.getName())
                    .isNotNull();
            org.assertj.core.api.Assertions.assertThat(authorization.value())
                    .isIn("hasAuthority('menu.read')", "hasAuthority('menu.manage')");
        }
    }
}
