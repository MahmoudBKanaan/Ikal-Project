package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.service.CustomerNotificationListService;
import com.ikal.ops.notification.domain.NotificationStatus;
import com.ikal.ops.notification.domain.NotificationType;
import com.ikal.ops.notification.dto.CustomerNotificationSummary;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerNotificationControllerTest {
    @Mock private CustomerNotificationListService notificationListService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CustomerNotificationController(notificationListService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void listsCurrentCustomersBilingualNotificationsWithBoundedPagination() throws Exception {
        PaginationRequest pagination = new PaginationRequest(0, 25);
        UUID id = UUID.randomUUID();
        var summary = new CustomerNotificationSummary(
                id, NotificationType.COMPLAINT, "Reply", "رد", "We replied",
                "تم الرد", NotificationStatus.UNREAD,
                Instant.parse("2026-07-14T10:00:00Z"), null);
        when(notificationListService.list(pagination, currentUser))
                .thenReturn(PageResponse.of(List.of(summary), pagination, 1));

        mockMvc.perform(get("/api/v1/customer/notifications")
                        .param("page", "0").param("size", "25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data.content[0].titleAr").value("رد"))
                .andExpect(jsonPath("$.data.content[0].messageAr").value("تم الرد"))
                .andExpect(jsonPath("$.data.content[0].status").value("UNREAD"))
                .andExpect(jsonPath("$.data.totalElements").value(1));

        verify(notificationListService).list(pagination, currentUser);
    }

    @Test
    void endpointRequiresAuthenticationAndDoesNotAcceptRecipientScope() throws Exception {
        var method = CustomerNotificationController.class.getDeclaredMethod(
                "list", CurrentUser.class, Integer.class, Integer.class);
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("isAuthenticated()");
        assertThat(method.getParameterTypes()).doesNotContain(UUID.class);
        assertThat(CustomerNotificationSummary.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("recipientUserId", "deletedAt", "deletedBy", "updatedBy");
    }

    @Test
    void usesGlobalPaginationDefaultsAndSerializesReadLifecycleState() throws Exception {
        PaginationRequest pagination = PaginationRequest.defaults();
        Instant createdAt = Instant.parse("2026-07-14T10:00:00Z");
        Instant readAt = Instant.parse("2026-07-14T10:05:00Z");
        var summary = new CustomerNotificationSummary(UUID.randomUUID(), NotificationType.SYSTEM,
                "Account update", "تحديث الحساب", "Updated", "تم التحديث",
                NotificationStatus.READ, createdAt, readAt);
        when(notificationListService.list(pagination, currentUser))
                .thenReturn(PageResponse.of(List.of(summary), pagination, 1));

        mockMvc.perform(get("/api/v1/customer/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.content[0].status").value("READ"))
                .andExpect(jsonPath("$.data.content[0].readAt").value(readAt.toString()));

        verify(notificationListService).list(pagination, currentUser);
    }
}
