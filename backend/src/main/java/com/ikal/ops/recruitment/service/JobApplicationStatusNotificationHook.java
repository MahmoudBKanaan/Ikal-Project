package com.ikal.ops.recruitment.service;

import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;

/** Hook to be invoked by the persisted application transition service when introduced. */
@FunctionalInterface
public interface JobApplicationStatusNotificationHook {
    void statusChanged(JobApplicationStatusChanged event);
}
