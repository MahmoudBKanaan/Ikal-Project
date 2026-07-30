package com.ikal.ops.notification.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.TemplateStatus;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Tag("unit")
class NotificationTemplateRepositoryContractTest {

    @Test
    void exposesActiveTemplateLookupByCodeAndChannelStatus() throws Exception {
        Method byCode = NotificationTemplateRepository.class.getMethod(
                "findByCodeAndDeletedAtIsNull", String.class);
        Method byChannel = NotificationTemplateRepository.class.getMethod(
                "findAllByChannelAndStatusAndDeletedAtIsNullOrderByCodeAsc",
                NotificationChannel.class, TemplateStatus.class);
        Method activeByCodeAndChannel = NotificationTemplateRepository.class.getMethod(
                "findByCodeAndChannelAndStatusAndDeletedAtIsNull",
                String.class, NotificationChannel.class, TemplateStatus.class);
        Method exists = NotificationTemplateRepository.class.getMethod(
                "existsByCodeAndDeletedAtIsNull", String.class);
        Method pagedList = NotificationTemplateRepository.class.getMethod(
                "findAllByDeletedAtIsNullOrderByCodeAsc", Pageable.class);

        assertThat(byCode.getReturnType()).isEqualTo(Optional.class);
        assertThat(byChannel.getReturnType()).isEqualTo(List.class);
        assertThat(activeByCodeAndChannel.getReturnType()).isEqualTo(Optional.class);
        assertThat(exists.getReturnType()).isEqualTo(boolean.class);
        assertThat(pagedList.getReturnType()).isEqualTo(Page.class);
    }
}
