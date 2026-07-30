package com.ikal.ops.security.service;

public interface LoginAttemptThrottle {
    void assertAllowed(String normalizedLogin);
    void recordFailure(String normalizedLogin);
    void recordSuccess(String normalizedLogin);
}
