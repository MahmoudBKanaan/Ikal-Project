package com.ikal.ops.security.service;

import java.util.Objects;

public record GoogleIdentity(String subject, String email) {
    public GoogleIdentity {
        subject = Objects.requireNonNull(subject, "subject is required");
        email = Objects.requireNonNull(email, "email is required");
    }
}
