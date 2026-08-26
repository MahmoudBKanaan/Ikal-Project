package com.ikal.ops.menu.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import com.ikal.ops.menu.dto.CreateMenuCategoryRequest;
import com.ikal.ops.menu.dto.MenuCategoryResponse;
import com.ikal.ops.menu.dto.ReorderMenuCategoriesRequest;
import com.ikal.ops.menu.service.MenuCategoryManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class MenuCategoryManagementControllerTest {
    @Mock private MenuCategoryManagementService service;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "menu-admin",
                Set.of("menu.read", "menu.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new MenuCategoryManagementController(service))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void searchesCategoriesOnNestedMenusPath() throws Exception {
        UUID menuId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/menus/{id}/categories", menuId)
                        .param("status", "ACTIVE")
                        .param("query", "Burger"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(service).search(eq(menuId), eq(null), eq(MenuCategoryStatus.ACTIVE), eq("Burger"), eq(user));
    }

    @Test
    void createsCategoryOnNestedMenusPath() throws Exception {
        UUID menuId = UUID.randomUUID();
        UUID iconFileId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menus/{id}/categories", menuId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "menuId":"%s",
                                  "nameEn":"Mains",
                                  "nameAr":"\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629",
                                  "iconFileId":"%s",
                                  "sortOrder":0
                                }
                                """.formatted(menuId, iconFileId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<CreateMenuCategoryRequest> request =
                ArgumentCaptor.forClass(CreateMenuCategoryRequest.class);
        verify(service).create(request.capture(), eq(user));
        org.assertj.core.api.Assertions.assertThat(request.getValue().menuId()).isEqualTo(menuId);
        org.assertj.core.api.Assertions.assertThat(request.getValue().nameEn()).isEqualTo("Mains");
        org.assertj.core.api.Assertions.assertThat(request.getValue().iconFileId()).isEqualTo(iconFileId.toString());
    }

    @Test
    void rejectsCreateWhenPathAndBodyMenuIdsDiffer() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        mockMvc.perform(post("/api/v1/menus/{id}/categories", UUID.randomUUID())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "menuId":"%s",
                                          "nameEn":"Mains",
                                          "nameAr":"\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629",
                                          "sortOrder":0
                                        }
                                        """.formatted(UUID.randomUUID()))))
                .hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updatesAndActivatesCategoryOnNestedMenusPath() throws Exception {
        UUID menuId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        MenuCategoryResponse response = new MenuCategoryResponse(
                categoryId, menuId, null, "Mains", "الرئيسية", 0, MenuCategoryStatus.ACTIVE, 1L);
        when(service.update(eq(categoryId), org.mockito.ArgumentMatchers.any(), eq(user))).thenReturn(response);
        when(service.activate(categoryId, 1L, user)).thenReturn(response);

        mockMvc.perform(patch("/api/v1/menus/{id}/categories/{categoryId}", menuId, categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "parentCategoryId":null,
                                  "nameEn":"Mains",
                                  "nameAr":"\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629",
                                  "iconFileId":"%s",
                                  "sortOrder":1,
                                  "version":1
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(categoryId.toString()));

        mockMvc.perform(post("/api/v1/menus/{id}/categories/{categoryId}/activate", menuId, categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void reordersCategoriesOnNestedMenusPath() throws Exception {
        UUID menuId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menus/{id}/categories/reorder", menuId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categories":[
                                    {
                                      "categoryId":"%s",
                                      "parentCategoryId":null,
                                      "sortOrder":0,
                                      "version":1
                                    }
                                  ]
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<ReorderMenuCategoriesRequest> request =
                ArgumentCaptor.forClass(ReorderMenuCategoriesRequest.class);
        verify(service).reorder(eq(menuId), request.capture(), eq(user));
        org.assertj.core.api.Assertions.assertThat(request.getValue().categories()).hasSize(1);
    }

    @Test
    void hidesCategoryFromADifferentMenu() throws Exception {
        UUID menuId = UUID.randomUUID();
        UUID otherMenuId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        when(service.get(categoryId, user)).thenReturn(new MenuCategoryResponse(
                categoryId, otherMenuId, null, "Mains", "الرئيسية", 0, MenuCategoryStatus.ACTIVE, 1L));

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        mockMvc.perform(get("/api/v1/menus/{id}/categories/{categoryId}", menuId, categoryId)))
                .hasRootCauseInstanceOf(NotFoundOrAccessDeniedException.class);
    }
}
