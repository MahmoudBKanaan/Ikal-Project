package com.ikal.ops.menu.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.menu.dto.CreateMenuItemPriceCommand;
import com.ikal.ops.menu.dto.CreateMenuItemPriceRequest;
import com.ikal.ops.menu.service.MenuItemPricingService;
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
class MenuItemPricingControllerTest {
    @Mock private MenuItemPricingService pricingService;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "pricing-admin",
                Set.of("menu.price.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new MenuItemPricingController(pricingService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void createsItemScopedPriceThroughRequestedRoute() throws Exception {
        UUID itemId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menu/items/{id}/prices", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "outletId":"%s",
                                  "price":"39.0000",
                                  "currency":"SAR",
                                  "taxIncluded":true,
                                  "validFrom":"2026-07-13"
                                }
                                """.formatted(outletId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<CreateMenuItemPriceCommand> command =
                ArgumentCaptor.forClass(CreateMenuItemPriceCommand.class);
        verify(pricingService).createPrice(command.capture(), eq(user));
        org.assertj.core.api.Assertions.assertThat(command.getValue().menuItemId()).isEqualTo(itemId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().outletId()).isEqualTo(outletId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().price())
                .isEqualByComparingTo("39.0000");
        org.assertj.core.api.Assertions.assertThat(command.getValue().currency()).isEqualTo("SAR");
    }

    @Test
    void rejectsNegativePrice() throws Exception {
        mockMvc.perform(post("/api/v1/menu/items/{id}/prices", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "price":-1,
                                  "currency":"SAR",
                                  "taxIncluded":true,
                                  "validFrom":"2026-07-13"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidCurrencyAndDateRange() throws Exception {
        mockMvc.perform(post("/api/v1/menu/items/{id}/prices", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "price":10,
                                  "currency":"sar",
                                  "taxIncluded":true,
                                  "validFrom":"2026-07-13",
                                  "validTo":"2026-07-12"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void endpointRequiresCanonicalMenuPriceManageAuthority() throws Exception {
        Method method = MenuItemPricingController.class.getDeclaredMethod(
                "createPrice", UUID.class, CurrentUser.class, CreateMenuItemPriceRequest.class);
        PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);

        org.assertj.core.api.Assertions.assertThat(authorization).isNotNull();
        org.assertj.core.api.Assertions.assertThat(authorization.value())
                .isEqualTo("hasAuthority('menu.price.manage')");
    }

    @Test
    void everyPricingOperationUsesOnlyCanonicalPriceAuthority() {
        java.util.Arrays.stream(MenuItemPricingController.class.getDeclaredMethods())
                .filter(method -> method.getAnnotation(
                        org.springframework.web.bind.annotation.RequestMapping.class) != null
                        || method.getAnnotation(org.springframework.web.bind.annotation.GetMapping.class) != null
                        || method.getAnnotation(org.springframework.web.bind.annotation.PostMapping.class) != null
                        || method.getAnnotation(org.springframework.web.bind.annotation.PatchMapping.class) != null)
                .forEach(method -> org.assertj.core.api.Assertions.assertThat(
                                method.getAnnotation(PreAuthorize.class))
                        .as(method.getName())
                        .isNotNull()
                        .extracting(PreAuthorize::value)
                        .isEqualTo("hasAuthority('menu.price.manage')"));
    }
}
