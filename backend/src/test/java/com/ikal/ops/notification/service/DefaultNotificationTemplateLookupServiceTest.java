package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import com.ikal.ops.notification.repository.NotificationTemplateRepository;
import java.util.Optional;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultNotificationTemplateLookupServiceTest {
    @Mock private NotificationTemplateRepository templates;

    @Test
    void resolvesActiveTemplateByNormalizedCodeAndExactChannel() {
        NotificationTemplate template = template(NotificationChannel.IN_APP);
        when(templates.findByCodeAndChannelAndStatusAndDeletedAtIsNull(
                "ORDER_READY", NotificationChannel.IN_APP, TemplateStatus.ACTIVE))
                .thenReturn(Optional.of(template));

        NotificationTemplate found = service().getActive(
                " order_ready ", NotificationChannel.IN_APP);

        assertThat(found).isSameAs(template);
        verify(templates).findByCodeAndChannelAndStatusAndDeletedAtIsNull(
                "ORDER_READY", NotificationChannel.IN_APP, TemplateStatus.ACTIVE);
    }

    @Test
    void missingInactiveSoftDeletedOrWrongChannelTemplateIsUnavailable() {
        when(templates.findByCodeAndChannelAndStatusAndDeletedAtIsNull(
                "ORDER_READY", NotificationChannel.EMAIL, TemplateStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getActive(
                "ORDER_READY", NotificationChannel.EMAIL))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    @Test
    void validatesLookupKeyBeforeRepositoryAccess() {
        assertThatThrownBy(() -> service().getActive(" ", NotificationChannel.IN_APP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("code is required");
        assertThatThrownBy(() -> service().getActive("bad-code", NotificationChannel.IN_APP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("code is invalid");
        assertThatThrownBy(() -> service().getActive("ORDER_READY", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("channel is required");
        verifyNoInteractions(templates);
    }

    private DefaultNotificationTemplateLookupService service() {
        return new DefaultNotificationTemplateLookupService(templates);
    }

    private static NotificationTemplate template(NotificationChannel channel) {
        return new NotificationTemplate("ORDER_READY", "Order ready", "الطلب جاهز",
                "Your order is ready.", "طلبك جاهز.", channel);
    }
}
