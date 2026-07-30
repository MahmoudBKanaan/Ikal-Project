package com.ikal.ops.security.service;

import java.util.Objects;

public record AppleIdentity(String subject, String email) {
    public AppleIdentity {
        subject = Objects.requireNonNull(subject, "subject is required");
    }
}
