package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.complaint.event.CustomerVisibleComplaintReplyCreated;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.notification.command.CreateInAppNotificationCommand;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.NotificationType;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class ComplaintReplyNotificationListenerTest {
    @Mock private CustomerRepository customers;
    @Mock private NotificationTemplateLookupService templates;
    @Mock private InAppNotificationCreationService creation;

    @Test
    void rendersAndCreatesBilingualComplaintNotificationForAccountCustomer() {
        UUID complaintId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID appUserId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        when(customers.findByIdAndDeletedAtIsNull(customerId)).thenReturn(Optional.of(customer));
        when(customer.hasAppUser()).thenReturn(true);
        when(customer.getAppUserId()).thenReturn(appUserId);
        when(templates.getActive("COMPLAINT_REPLY_IN_APP", NotificationChannel.IN_APP))
                .thenReturn(template());

        listener().onCustomerVisibleReply(event(complaintId, customerId, actorId));

        ArgumentCaptor<CreateInAppNotificationCommand> command =
                ArgumentCaptor.forClass(CreateInAppNotificationCommand.class);
        verify(creation).create(command.capture(), org.mockito.ArgumentMatchers.eq(actorId));
        assertThat(command.getValue().recipientUserId()).isEqualTo(appUserId);
        assertThat(command.getValue().type()).isEqualTo(NotificationType.COMPLAINT);
        assertThat(command.getValue().titleEn()).isEqualTo("New complaint reply");
        assertThat(command.getValue().titleAr()).isEqualTo("رد جديد على الشكوى");
        assertThat(command.getValue().messageEn())
                .isEqualTo("New reply for complaint " + complaintId + ".");
        assertThat(command.getValue().messageAr())
                .isEqualTo("رد جديد للشكوى " + complaintId + ".");
    }

    @Test
    void skipsDeletedMissingOrGuestCustomerIdentity() {
        UUID customerId = UUID.randomUUID();
        when(customers.findByIdAndDeletedAtIsNull(customerId)).thenReturn(Optional.empty());
        listener().onCustomerVisibleReply(event(UUID.randomUUID(), customerId, UUID.randomUUID()));
        verify(templates, never()).getActive(any(), any());
        verify(creation, never()).create(any(), any());

        UUID unlinkedId = UUID.randomUUID();
        Customer unlinked = org.mockito.Mockito.mock(Customer.class);
        when(customers.findByIdAndDeletedAtIsNull(unlinkedId)).thenReturn(Optional.of(unlinked));
        when(unlinked.hasAppUser()).thenReturn(false);
        listener().onCustomerVisibleReply(event(UUID.randomUUID(), unlinkedId, UUID.randomUUID()));
        verify(templates, never()).getActive(any(), any());
        verify(creation, never()).create(any(), any());
    }

    @Test
    void listenerRunsAfterCommitAndTemplateIsSeededWithoutReplyBody() throws Exception {
        TransactionalEventListener annotation = ComplaintReplyNotificationListener.class
                .getMethod("onCustomerVisibleReply", CustomerVisibleComplaintReplyCreated.class)
                .getAnnotation(TransactionalEventListener.class);
        assertThat(annotation.phase()).isEqualTo(TransactionPhase.AFTER_COMMIT);

        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V125__seed_complaint_reply_notification_template.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(migration)
                .contains("COMPLAINT_REPLY_IN_APP")
                .contains("{{complaintId}}")
                .contains("'IN_APP', 'ACTIVE'")
                .doesNotContain("replyBody", "{{body}}")
                .contains("ON CONFLICT (code) DO NOTHING");
    }

    private ComplaintReplyNotificationListener listener() {
        return new ComplaintReplyNotificationListener(customers, templates,
                new DefaultLocalizedNotificationRenderer(), creation);
    }

    private static NotificationTemplate template() {
        return new NotificationTemplate("COMPLAINT_REPLY_IN_APP",
                "New complaint reply", "رد جديد على الشكوى",
                "New reply for complaint {{complaintId}}.",
                "رد جديد للشكوى {{complaintId}}.", NotificationChannel.IN_APP);
    }

    private static CustomerVisibleComplaintReplyCreated event(
            UUID complaintId, UUID customerId, UUID actorId) {
        return new CustomerVisibleComplaintReplyCreated(
                complaintId, customerId, actorId, Instant.parse("2026-07-14T12:00:00Z"));
    }
}
