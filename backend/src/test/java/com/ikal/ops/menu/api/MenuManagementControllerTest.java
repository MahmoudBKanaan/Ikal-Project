package com.ikal.ops.menu.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.menu.dto.CreateMenuCommand;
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
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "menu-admin",
                Set.of("menu.read", "menu.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new MenuManagementController(menus))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void createsBilingualMenuThroughCanonicalMenusRoute() throws Exception {
        UUID brandId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menus")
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
