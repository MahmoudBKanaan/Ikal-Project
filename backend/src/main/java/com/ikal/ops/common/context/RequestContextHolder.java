package com.ikal.ops.common.context;

import java.util.Objects;
import java.util.Optional;

public final class RequestContextHolder {

    private static final ThreadLocal<RequestContext> CONTEXT = new ThreadLocal<>();

    private RequestContextHolder() {
    }

    public static void set(RequestContext requestContext) {
        CONTEXT.set(Objects.requireNonNull(requestContext, "requestContext is required"));
    }

    public static Optional<RequestContext> get() {
        return Optional.ofNullable(CONTEXT.get());
    }

    public static RequestContext require() {
        return get().orElseThrow(() -> new IllegalStateException("RequestContext is not available"));
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
