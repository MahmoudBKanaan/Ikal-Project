package com.ikal.ops.notification.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.notification.domain.NotificationStatus;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Tag("unit")
class NotificationRepositoryContractTest {

    @Test
    void exposesOnlyRecipientScopedActiveNotificationReads() throws Exception {
        Method byId = NotificationRepository.class.getMethod(
                "findByIdAndRecipientUserIdAndDeletedAtIsNull", UUID.class, UUID.class);
        Method list = NotificationRepository.class.getMethod(
                "findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDesc", UUID.class);
        Method unreadCount = NotificationRepository.class.getMethod(
                "countByRecipientUserIdAndStatusAndDeletedAtIsNull",
                UUID.class, NotificationStatus.class);
        Method pagedList = NotificationRepository.class.getMethod(
                "findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDescIdDesc",
                UUID.class, Pageable.class);

        assertThat(byId.getReturnType()).isEqualTo(Optional.class);
        assertThat(list.getReturnType()).isEqualTo(List.class);
        assertThat(unreadCount.getReturnType()).isEqualTo(long.class);
        assertThat(pagedList.getReturnType()).isEqualTo(Page.class);
    }
}
