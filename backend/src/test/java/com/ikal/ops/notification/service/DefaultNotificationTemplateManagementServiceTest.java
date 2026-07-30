package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import com.ikal.ops.notification.repository.NotificationTemplateRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Optional;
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
class DefaultNotificationTemplateManagementServiceTest {
    @Mock private NotificationTemplateRepository templates;

    private final CurrentUser actor = new CurrentUser(
            UUID.randomUUID(), UUID.randomUUID(), "manager", Set.of(), Set.of());

    @Test
    void listsActiveRowsInStableCodeOrderWithPagination() {
        PaginationRequest pagination = new PaginationRequest(0, 25);
        NotificationTemplate template = template();
        when(templates.findAllByDeletedAtIsNullOrderByCodeAsc(pagination.toPageable()))
                .thenReturn(new PageImpl<>(List.of(template), pagination.toPageable(), 1));

        var result = service().list(pagination, actor);

        assertThat(result.content()).singleElement().satisfies(response -> {
            assertThat(response.code()).isEqualTo("ORDER_READY_IN_APP");
            assertThat(response.titleAr()).isEqualTo("الطلب جاهز");
            assertThat(response.channel()).isEqualTo(NotificationChannel.IN_APP);
        });
    }

    @Test
    void createsNormalizedBilingualTemplateAndRejectsDuplicateCode() {
        when(templates.save(org.mockito.ArgumentMatchers.any(NotificationTemplate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        NotificationTemplate created = service().create(" order_ready_in_app ", "Order ready",
                "الطلب جاهز", "Your order is ready", "طلبك جاهز",
                NotificationChannel.IN_APP, actor);

        assertThat(created.getCode()).isEqualTo("ORDER_READY_IN_APP");
        assertThat(created.getCreatedBy()).isEqualTo(actor.userId());
        verify(templates).existsByCodeAndDeletedAtIsNull("ORDER_READY_IN_APP");

        when(templates.existsByCodeAndDeletedAtIsNull("ORDER_READY_IN_APP")).thenReturn(true);
        assertThatThrownBy(() -> service().create("ORDER_READY_IN_APP", "Title", "عنوان",
                "Body", "نص", NotificationChannel.IN_APP, actor))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updatesContentChannelAndStatusWithoutChangingCode() {
        NotificationTemplate template = template();
        UUID id = UUID.randomUUID();
        when(templates.findById(id)).thenReturn(Optional.of(template));
        when(templates.save(template)).thenReturn(template);

        NotificationTemplate updated = service().update(id, "Ready by SMS", "جاهز برسالة",
                "Collect now", "استلم الآن", NotificationChannel.SMS,
                TemplateStatus.INACTIVE, actor);

        assertThat(updated.getCode()).isEqualTo("ORDER_READY_IN_APP");
        assertThat(updated.getTitleAr()).isEqualTo("جاهز برسالة");
        assertThat(updated.getChannel()).isEqualTo(NotificationChannel.SMS);
        assertThat(updated.getStatus()).isEqualTo(TemplateStatus.INACTIVE);
        assertThat(updated.getUpdatedBy()).isEqualTo(actor.userId());
    }

    @Test
    void refusesToUpdateSoftDeletedOrUnknownTemplate() {
        UUID deletedId = UUID.randomUUID();
        NotificationTemplate deleted = template();
        deleted.markDeleted(actor.userId());
        when(templates.findById(deletedId)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service().update(deletedId, "Title", "عنوان", "Body", "نص",
                NotificationChannel.IN_APP, TemplateStatus.ACTIVE, actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        UUID missingId = UUID.randomUUID();
        when(templates.findById(missingId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().update(missingId, "Title", "عنوان", "Body", "نص",
                NotificationChannel.IN_APP, TemplateStatus.ACTIVE, actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    private DefaultNotificationTemplateManagementService service() {
        return new DefaultNotificationTemplateManagementService(templates);
    }

    private static NotificationTemplate template() {
        return new NotificationTemplate("ORDER_READY_IN_APP", "Order ready", "الطلب جاهز",
                "Your order is ready", "طلبك جاهز", NotificationChannel.IN_APP);
    }
}
