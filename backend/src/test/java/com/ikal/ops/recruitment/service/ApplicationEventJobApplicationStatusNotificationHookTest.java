package com.ikal.ops.recruitment.service;

import static org.mockito.Mockito.verify;

import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

@Tag("unit")
class ApplicationEventJobApplicationStatusNotificationHookTest {

    @Test
    void publishesAuditableStatusTransitionForNotificationConsumers() {
        ApplicationEventPublisher publisher = org.mockito.Mockito.mock(
                ApplicationEventPublisher.class);
        ApplicationEventJobApplicationStatusNotificationHook hook =
                new ApplicationEventJobApplicationStatusNotificationHook(publisher);
        JobApplicationStatusChanged event = new JobApplicationStatusChanged(
                UUID.randomUUID(), "applicant@example.com", "en",
                JobApplicationStatus.UNDER_REVIEW, JobApplicationStatus.SHORTLISTED,
                UUID.randomUUID(), Instant.parse("2026-07-14T12:00:00Z"));

        hook.statusChanged(event);

        verify(publisher).publishEvent(event);
    }
}
