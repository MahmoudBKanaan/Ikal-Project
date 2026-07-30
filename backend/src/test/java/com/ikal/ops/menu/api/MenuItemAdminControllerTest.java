package com.ikal.ops.menu.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.menu.dto.ClarifyMenuItemsCommand;
import com.ikal.ops.menu.service.MenuItemAdminService;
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
class MenuItemAdminControllerTest {
    @Mock private MenuItemAdminService adminService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "menu-admin", Set.of("menu.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new MenuItemAdminController(adminService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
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
    void everyAdminEndpointRequiresMenuManage() {
        for (Method method : MenuItemAdminController.class.getDeclaredMethods()) {
            if (method.isAnnotationPresent(org.springframework.web.bind.annotation.PostMapping.class)) {
                PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);
                org.assertj.core.api.Assertions.assertThat(authorization).isNotNull();
                org.assertj.core.api.Assertions.assertThat(authorization.value())
                        .isEqualTo("hasAuthority('menu.manage')");
            }
        }
    }
}
