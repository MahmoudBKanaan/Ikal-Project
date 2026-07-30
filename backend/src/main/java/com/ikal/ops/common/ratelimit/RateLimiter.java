package com.ikal.ops.common.ratelimit;

/** Application boundary for consuming one request from a named, subject-specific rate bucket. */
public interface RateLimiter {

    void consume(String namespace, String subject, RateLimitPolicy policy);
}
