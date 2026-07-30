package com.ikal.ops.notification.service;

import com.ikal.ops.complaint.event.CustomerVisibleComplaintReplyCreated;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.notification.command.CreateInAppNotificationCommand;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.NotificationType;
import com.ikal.ops.notification.dto.LocalizedNotificationContent;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Creates an in-app alert after a customer-visible complaint reply commits. */
@Component
public class ComplaintReplyNotificationListener {
    private static final String TEMPLATE_CODE = "COMPLAINT_REPLY_IN_APP";

    private final CustomerRepository customerRepository;
    private final NotificationTemplateLookupService templateLookupService;
    private final LocalizedNotificationRenderer renderer;
    private final InAppNotificationCreationService creationService;

    public ComplaintReplyNotificationListener(
            CustomerRepository customerRepository,
            NotificationTemplateLookupService templateLookupService,
            LocalizedNotificationRenderer renderer,
            InAppNotificationCreationService creationService) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.templateLookupService = Objects.requireNonNull(
                templateLookupService, "templateLookupService is required");
        this.renderer = Objects.requireNonNull(renderer, "renderer is required");
        this.creationService = Objects.requireNonNull(
                creationService, "creationService is required");
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCustomerVisibleReply(CustomerVisibleComplaintReplyCreated transition) {
        CustomerVisibleComplaintReplyCreated event = Objects.requireNonNull(
                transition, "transition is required");
        Customer customer = customerRepository.findByIdAndDeletedAtIsNull(event.customerId())
                .filter(Customer::hasAppUser)
                .orElse(null);
        if (customer == null) {
            return;
        }
        NotificationTemplate template = templateLookupService.getActive(
                TEMPLATE_CODE, NotificationChannel.IN_APP);
        Map<String, String> variables = Map.of(
                "complaintId", event.complaintId().toString());
        LocalizedNotificationContent english = renderer.render(template, "en", variables);
        LocalizedNotificationContent arabic = renderer.render(template, "ar", variables);
        creationService.create(new CreateInAppNotificationCommand(
                customer.getAppUserId(), NotificationType.COMPLAINT,
                english.title(), arabic.title(), english.message(), arabic.message()),
                event.actorUserId());
    }
}
