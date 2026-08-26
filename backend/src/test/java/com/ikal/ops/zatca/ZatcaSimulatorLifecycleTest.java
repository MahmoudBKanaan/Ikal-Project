package com.ikal.ops.zatca;

import static org.assertj.core.api.Assertions.*;

import com.ikal.ops.zatca.domain.ZatcaSubmission;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ZatcaSimulatorLifecycleTest {
    @Test void acceptsAndRejectsOnlyRequestedSubmissions() {
        ZatcaSubmission accepted = submission();
        accepted.applyOutcome("ACCEPTED", "accepted", "SIM-1", "{}");
        assertThat(accepted.getStatus()).isEqualTo("ACCEPTED");
        assertThatThrownBy(() -> accepted.applyOutcome("REJECTED", "rejected", null, "{}"))
                .hasMessageContaining("requested");
        ZatcaSubmission rejected = submission();
        rejected.applyOutcome("REJECTED", "rejected", null, "{}");
        assertThat(rejected.getStatus()).isEqualTo("REJECTED");
    }

    @Test void delayedSubmissionCanRetryExactlyOncePerAttempt() {
        ZatcaSubmission value = submission();
        value.markRetryable(Instant.parse("2026-08-23T12:05:00Z"), "{}");
        assertThat(value.getStatus()).isEqualTo("RETRYABLE_FAILURE");
        assertThat(value.getAttemptCount()).isEqualTo(1);
        value.retry();
        assertThat(value.getStatus()).isEqualTo("REQUESTED");
        assertThat(value.getAttemptCount()).isEqualTo(2);
        assertThatThrownBy(value::retry).hasMessageContaining("delayed or timed-out");
    }

    private static ZatcaSubmission submission() {
        return new ZatcaSubmission(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "a".repeat(64));
    }
}
