package com.ikal.ops.notification;

import static org.assertj.core.api.Assertions.*;

import com.ikal.ops.notification.domain.*;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationManagementDomainTest {
    @Test
    void failedDispatchCanRetryButSuccessfulDispatchCannot() {
        NotificationDispatch dispatch = new NotificationDispatch(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), NotificationChannel.SMS, "ar");
        dispatch.recordFailure("missing phone");
        assertThat(dispatch.getStatus()).isEqualTo(NotificationDispatchStatus.FAILED);
        assertThat(dispatch.getAttemptCount()).isEqualTo(1);

        dispatch.recordSent(Instant.parse("2026-08-21T18:00:00Z"));
        assertThat(dispatch.getStatus()).isEqualTo(NotificationDispatchStatus.SENT);
        assertThat(dispatch.getAttemptCount()).isEqualTo(2);
        assertThat(dispatch.getLastError()).isNull();
        assertThatThrownBy(() -> dispatch.recordFailure("provider timeout"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be retried");
    }

    @Test
    void deliveryAttemptCapturesAnImmutableSafeProviderProjection() {
        NotificationDeliveryAttempt attempt = NotificationDeliveryAttempt.failed(
                UUID.randomUUID(), UUID.randomUUID(), 2, NotificationChannel.PUSH,
                "***token", "gateway unavailable", UUID.randomUUID(), Instant.now());
        assertThat(attempt.getAttemptNumber()).isEqualTo(2);
        assertThat(attempt.getStatus()).isEqualTo(NotificationDeliveryStatus.FAILED);
        assertThat(attempt.getProvider()).isEqualTo("LOCAL_GATEWAY");
        assertThat(attempt.getExternalId()).isNull();
    }
}
