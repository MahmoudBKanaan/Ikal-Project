package com.ikal.ops.notification.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import com.ikal.ops.notification.service.NotificationTemplateManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class NotificationTemplateManagementControllerTest {
    @Mock private NotificationTemplateManagementService templates;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "manager", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new NotificationTemplateManagementController(templates))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void listsTemplatesWithBoundedPagination() throws Exception {
        PaginationRequest pagination = new PaginationRequest(0, 25);
        when(templates.list(pagination, actor)).thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/notifications/templates")
                        .param("page", "0").param("size", "25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.size").value(25));

        verify(templates).list(pagination, actor);
    }

    @Test
    void createsAndUpdatesBilingualTemplate() throws Exception {
        NotificationTemplate template = new NotificationTemplate("ORDER_READY_IN_APP",
                "Order ready", "الطلب جاهز", "Your order is ready", "طلبك جاهز",
                NotificationChannel.IN_APP);
        when(templates.create("ORDER_READY_IN_APP", "Order ready", "الطلب جاهز",
                "Your order is ready", "طلبك جاهز", NotificationChannel.IN_APP, actor))
                .thenReturn(template);

        mockMvc.perform(post("/api/v1/notifications/templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"ORDER_READY_IN_APP","titleEn":"Order ready",
                                 "titleAr":"الطلب جاهز","bodyEn":"Your order is ready",
                                 "bodyAr":"طلبك جاهز","channel":"IN_APP"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("ORDER_READY_IN_APP"))
                .andExpect(jsonPath("$.data.titleAr").value("الطلب جاهز"));

        UUID id = UUID.randomUUID();
        when(templates.update(id, "SMS title", "عنوان الرسالة", "SMS body", "نص الرسالة",
                NotificationChannel.SMS, TemplateStatus.INACTIVE, actor)).thenReturn(template);
        mockMvc.perform(patch("/api/v1/notifications/templates/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titleEn":"SMS title","titleAr":"عنوان الرسالة",
                                 "bodyEn":"SMS body","bodyAr":"نص الرسالة",
                                 "channel":"SMS","status":"INACTIVE"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void appliesSeparateReadAndManagePermissions() throws Exception {
        assertThat(NotificationTemplateManagementController.class.getDeclaredMethod(
                "list", CurrentUser.class, Integer.class, Integer.class)
                .getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('notification.read')");
        assertThat(NotificationTemplateManagementController.class.getDeclaredMethod(
                "create", CurrentUser.class,
                com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.CreateRequest.class)
                .getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('notification.manage')");
        assertThat(NotificationTemplateManagementController.class.getDeclaredMethod(
                "update", UUID.class, CurrentUser.class,
                com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.UpdateRequest.class)
                .getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('notification.manage')");
    }

    @Test
    void rejectsIncompleteOrNonBilingualTemplateBeforeService() throws Exception {
        mockMvc.perform(post("/api/v1/notifications/templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"ORDER_READY","titleEn":"Order ready",
                                 "titleAr":" ","bodyEn":"Ready","bodyAr":"جاهز",
                                 "channel":"IN_APP"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(templates);
    }
}
