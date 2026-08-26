package com.ikal.ops.common.context;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class OutboundRequestContextTest {

    @AfterEach
    void clearContext() {
        RequestContextHolder.clear();
    }

    @Test
    void propagatesRequestAndCorrelationIdsToProviderCalls() {
        UUID requestId = UUID.fromString("00000000-0000-4000-8000-000000000265");
        RequestContextHolder.set(RequestContext.anonymous(
                requestId, "en", null, null, null, "provider-chain-265"));

        HttpRequest request = OutboundRequestContext.apply(
                HttpRequest.newBuilder(URI.create("https://provider.invalid/health"))).GET().build();

        assertThat(request.headers().firstValue(RequestContextFilter.REQUEST_ID_HEADER))
                .contains(requestId.toString());
        assertThat(request.headers().firstValue(RequestContextFilter.CORRELATION_ID_HEADER))
                .contains("provider-chain-265");
    }

    @Test
    void leavesBackgroundCallsUncorrelatedWhenNoRequestContextExists() {
        HttpRequest request = OutboundRequestContext.apply(
                HttpRequest.newBuilder(URI.create("https://provider.invalid/health"))).GET().build();

        assertThat(request.headers().firstValue(RequestContextFilter.REQUEST_ID_HEADER)).isEmpty();
        assertThat(request.headers().firstValue(RequestContextFilter.CORRELATION_ID_HEADER)).isEmpty();
    }
}
