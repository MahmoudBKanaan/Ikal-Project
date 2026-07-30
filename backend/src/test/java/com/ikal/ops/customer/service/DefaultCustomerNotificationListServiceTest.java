package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationStatus;
import com.ikal.ops.notification.domain.NotificationType;
import com.ikal.ops.notification.repository.NotificationRepository;
import com.ikal.ops.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerNotificationListServiceTest {
    @Mock private NotificationRepository notificationRepository;
    @Mock private Notification notification;

    @Test
    void listsOnlyAuthenticatedUsersNotificationsAndMapsCustomerSafeFields() {
        UUID userId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                userId, UUID.randomUUID(), "customer", Set.of(), Set.of());
        PaginationRequest pagination = new PaginationRequest(1, 10);
        Instant createdAt = Instant.parse("2026-07-14T10:00:00Z");
        UUID notificationId = UUID.randomUUID();
        when(notificationRepository
                .findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDescIdDesc(
                        userId, pagination.toPageable()))
                .thenReturn(new PageImpl<>(
                        List.of(notification), pagination.toPageable(), 11));
        when(notification.getId()).thenReturn(notificationId);
        when(notification.getType()).thenReturn(NotificationType.ORDER);
        when(notification.getTitleEn()).thenReturn("Order ready");
        when(notification.getTitleAr()).thenReturn("الطلب جاهز");
        when(notification.getMessageEn()).thenReturn("Your order is ready");
        when(notification.getMessageAr()).thenReturn("طلبك جاهز");
        when(notification.getStatus()).thenReturn(NotificationStatus.UNREAD);
        when(notification.getCreatedAt()).thenReturn(createdAt);

        var result = new DefaultCustomerNotificationListService(notificationRepository)
                .list(pagination, user);

        assertThat(result.totalElements()).isEqualTo(11);
        assertThat(result.content()).singleElement().satisfies(summary -> {
            assertThat(summary.id()).isEqualTo(notificationId);
            assertThat(summary.titleAr()).isEqualTo("الطلب جاهز");
            assertThat(summary.messageAr()).isEqualTo("طلبك جاهز");
            assertThat(summary.status()).isEqualTo(NotificationStatus.UNREAD);
            assertThat(summary.createdAt()).isEqualTo(createdAt);
        });
        verify(notificationRepository)
                .findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDescIdDesc(
                        userId, pagination.toPageable());
    }
}
