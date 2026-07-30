package com.ikal.ops.notification.service;

import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Atomically enqueues optional email delivery for candidate-visible recruitment outcomes. */
@Component
public class JobApplicationStatusNotificationListener {
    private static final String AGGREGATE_TYPE = "JobApplication";
    private static final String EVENT_TYPE = "JobApplication.StatusNotificationRequested";
    private final OutboxEventRepository outbox;

    public JobApplicationStatusNotificationListener(OutboxEventRepository outbox) {
        this.outbox = Objects.requireNonNull(outbox, "outbox is required");
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void onStatusChanged(JobApplicationStatusChanged event) {
        JobApplicationStatusChanged transition = Objects.requireNonNull(
                event, "event is required");
        String templateCode = templateCode(transition.toStatus());
        if (templateCode == null) return;
        String payload = "{\"applicationId\":\"" + transition.applicationId()
                + "\",\"status\":\"" + transition.toStatus()
                + "\",\"locale\":\"" + transition.locale()
                + "\",\"templateCode\":\"" + templateCode + "\"}";
        outbox.save(new OutboxEvent(
                AGGREGATE_TYPE, transition.applicationId(), EVENT_TYPE, payload));
    }

    private static String templateCode(JobApplicationStatus status) {
        return switch (status) {
            case SHORTLISTED -> "JOB_APPLICATION_SHORTLISTED_EMAIL";
            case INTERVIEW -> "JOB_APPLICATION_INTERVIEW_EMAIL";
            case ACCEPTED -> "JOB_APPLICATION_ACCEPTED_EMAIL";
            case REJECTED -> "JOB_APPLICATION_REJECTED_EMAIL";
            default -> null;
        };
    }
}
