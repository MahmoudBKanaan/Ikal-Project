package com.ikal.ops.common.context;

import java.net.http.HttpRequest;

/** Propagates the current safe request trail to HTTP provider adapters. */
public final class OutboundRequestContext {

    private OutboundRequestContext() {
    }

    public static HttpRequest.Builder apply(HttpRequest.Builder builder) {
        RequestContextHolder.get().ifPresent(context -> builder
                .header(RequestContextFilter.REQUEST_ID_HEADER, context.requestId().toString())
                .header(RequestContextFilter.CORRELATION_ID_HEADER, context.correlationId()));
        return builder;
    }
}
