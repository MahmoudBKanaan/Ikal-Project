package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.domain.OutboxStatus;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;
import java.time.Instant;
import java.util.List;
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
class JobApplicationStatusNotificationListenerTest {
    @Mock private OutboxEventRepository outbox;

    @Test
    void enqueuesDurableEventsForCandidateVisibleOutcomesWithoutApplicantPii() {
        List<JobApplicationStatus> statuses = List.of(
                JobApplicationStatus.SHORTLISTED,
                JobApplicationStatus.INTERVIEW,
                JobApplicationStatus.ACCEPTED,
                JobApplicationStatus.REJECTED);
        statuses.forEach(status -> listener().onStatusChanged(event(status, "ar")));

        ArgumentCaptor<OutboxEvent> events = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outbox, times(4)).save(events.capture());
        assertThat(events.getAllValues()).allSatisfy(event -> {
            assertThat(event.getAggregateType()).isEqualTo("JobApplication");
            assertThat(event.getEventType())
                    .isEqualTo("JobApplication.StatusNotificationRequested");
            assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
            assertThat(event.getPayloadJson())
                    .contains(event.getAggregateId().toString(), "\"locale\":\"ar\"",
                            "\"templateCode\":\"JOB_APPLICATION_")
                    .doesNotContain("applicant@example.com", "applicantEmail");
        });
    }

    @Test
    void skipsStatusesThatDoNotRequireExternalNotification() {
        listener().onStatusChanged(event(JobApplicationStatus.UNDER_REVIEW, "en"));
        listener().onStatusChanged(event(JobApplicationStatus.WITHDRAWN, "en"));

        verify(outbox, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void enqueuesBeforeCommitSoBusinessChangeAndOutboxRecordAreAtomic() throws Exception {
        TransactionalEventListener annotation = JobApplicationStatusNotificationListener.class
                .getMethod("onStatusChanged", JobApplicationStatusChanged.class)
                .getAnnotation(TransactionalEventListener.class);

        assertThat(annotation.phase()).isEqualTo(TransactionPhase.BEFORE_COMMIT);
    }

    private JobApplicationStatusNotificationListener listener() {
        return new JobApplicationStatusNotificationListener(outbox);
    }

    private static JobApplicationStatusChanged event(JobApplicationStatus status, String locale) {
        JobApplicationStatus from = status == JobApplicationStatus.UNDER_REVIEW
                ? JobApplicationStatus.SUBMITTED : JobApplicationStatus.UNDER_REVIEW;
        return new JobApplicationStatusChanged(UUID.randomUUID(), "Applicant@Example.com", locale,
                from, status, UUID.randomUUID(),
                Instant.parse("2026-07-14T12:00:00Z"));
    }
}
