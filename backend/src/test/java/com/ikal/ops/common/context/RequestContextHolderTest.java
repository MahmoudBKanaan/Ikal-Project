package com.ikal.ops.common.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RequestContextHolderTest {

    @AfterEach
    void clearContext() {
        RequestContextHolder.clear();
    }

    @Test
    void getReturnsEmptyWhenContextHasNotBeenSet() {
        assertThat(RequestContextHolder.get()).isEmpty();
    }

    @Test
    void setStoresContextForCurrentThread() {
        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), "en");

        RequestContextHolder.set(context);

        assertThat(RequestContextHolder.get()).contains(context);
        assertThat(RequestContextHolder.require()).isEqualTo(context);
    }

    @Test
    void setRequiresContext() {
        assertThatThrownBy(() -> RequestContextHolder.set(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("requestContext is required");
    }

    @Test
    void requireFailsWhenContextHasNotBeenSet() {
        assertThatThrownBy(RequestContextHolder::require)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("RequestContext is not available");
    }

    @Test
    void clearRemovesContextForCurrentThread() {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "en"));

        RequestContextHolder.clear();

        assertThat(RequestContextHolder.get()).isEmpty();
    }

    @Test
    void holderDoesNotLeakContextAcrossThreads() throws InterruptedException {
        RequestContext context = RequestContext.anonymous(UUID.randomUUID(), "en");
        AtomicReference<Optional<RequestContext>> childThreadContext = new AtomicReference<>();
        RequestContextHolder.set(context);

        Thread childThread = new Thread(() -> childThreadContext.set(RequestContextHolder.get()));
        childThread.start();
        childThread.join();

        assertThat(RequestContextHolder.get()).contains(context);
        assertThat(childThreadContext.get()).isEmpty();
    }

    @Test
    void childThreadContextDoesNotReplaceParentContext() throws InterruptedException {
        RequestContext parentContext = RequestContext.anonymous(UUID.randomUUID(), "en");
        RequestContext childContext = RequestContext.anonymous(UUID.randomUUID(), "ar");
        RequestContextHolder.set(parentContext);

        Thread childThread = new Thread(() -> {
            RequestContextHolder.set(childContext);
            RequestContextHolder.clear();
        });
        childThread.start();
        childThread.join();

        assertThat(RequestContextHolder.get()).contains(parentContext);
    }
}
