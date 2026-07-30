package com.ikal.ops.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class RateLimitPolicyTest {

    @Test
    void createsValidatedPolicy() {
        RateLimitPolicy policy = new RateLimitPolicy(
                10, Duration.ofMinutes(1), RateLimitCategory.PUBLIC_FORM, true);

        assertThat(policy.maximumRequests()).isEqualTo(10);
        assertThat(policy.window()).isEqualTo(Duration.ofMinutes(1));
        assertThat(policy.category()).isEqualTo(RateLimitCategory.PUBLIC_FORM);
        assertThat(policy.failClosed()).isTrue();
    }

    @Test
    void rejectsInvalidPolicy() {
        assertThatThrownBy(() -> new RateLimitPolicy(
                        0, Duration.ofMinutes(1), RateLimitCategory.GENERIC, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimitPolicy(
                        1, Duration.ZERO, RateLimitCategory.GENERIC, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimitPolicy(1, Duration.ofMinutes(1), null, false))
                .isInstanceOf(NullPointerException.class);
    }
}
