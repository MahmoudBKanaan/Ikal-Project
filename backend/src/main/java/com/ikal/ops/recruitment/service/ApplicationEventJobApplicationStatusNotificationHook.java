package com.ikal.ops.recruitment.service;

import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class ApplicationEventJobApplicationStatusNotificationHook
        implements JobApplicationStatusNotificationHook {
    private final ApplicationEventPublisher eventPublisher;

    public ApplicationEventJobApplicationStatusNotificationHook(
            ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher is required");
    }

    @Override
    public void statusChanged(JobApplicationStatusChanged event) {
        eventPublisher.publishEvent(Objects.requireNonNull(event, "event is required"));
    }
}
