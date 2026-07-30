package com.ikal.ops.menu.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.menu.dto.SetBranchAvailabilityCommand;
import com.ikal.ops.menu.dto.SetBranchAvailabilityRequest;
import com.ikal.ops.menu.service.AvailabilityService;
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
class MenuItemAvailabilityControllerTest {
    @Mock private AvailabilityService availabilityService;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "availability-admin",
                Set.of("menu.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new MenuItemAvailabilityController(availabilityService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void marksItemUnavailableAtOutletThroughRequestedRoute() throws Exception {
        UUID itemId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/menu/items/{id}/availability", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "outletId":"%s",
                                  "available":false,
                                  "unavailableReasonEn":"Sold out",
                                  "unavailableReasonAr":"\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646"
                                }
                                """.formatted(outletId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<SetBranchAvailabilityCommand> command =
                ArgumentCaptor.forClass(SetBranchAvailabilityCommand.class);
        verify(availabilityService).setAvailability(command.capture(), eq(user));
        org.assertj.core.api.Assertions.assertThat(command.getValue().menuItemId()).isEqualTo(itemId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().outletId()).isEqualTo(outletId);
        org.assertj.core.api.Assertions.assertThat(command.getValue().available()).isFalse();
        org.assertj.core.api.Assertions.assertThat(command.getValue().unavailableReasonAr())
                .isEqualTo("\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646");
    }

    @Test
    void permitsAvailableStateWithoutReasons() throws Exception {
        mockMvc.perform(post("/api/v1/menu/items/{id}/availability", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "outletId":"%s",
                                  "available":true
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsUnavailableStateWithoutBothBilingualReasons() throws Exception {
        mockMvc.perform(post("/api/v1/menu/items/{id}/availability", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "outletId":"%s",
                                  "available":false,
                                  "unavailableReasonEn":"Sold out"
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMissingOutlet() throws Exception {
        mockMvc.perform(post("/api/v1/menu/items/{id}/availability", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + "\"available\":true}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void endpointRequiresMenuManageAuthority() throws Exception {
        Method method = MenuItemAvailabilityController.class.getDeclaredMethod(
                "setAvailability", UUID.class, CurrentUser.class,
                SetBranchAvailabilityRequest.class);
        PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);

        org.assertj.core.api.Assertions.assertThat(authorization).isNotNull();
        org.assertj.core.api.Assertions.assertThat(authorization.value())
                .isEqualTo("hasAuthority('menu.manage')");
    }
}
