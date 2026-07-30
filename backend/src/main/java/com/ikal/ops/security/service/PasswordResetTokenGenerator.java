package com.ikal.ops.security.service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** Generates 256-bit URL-safe reset tokens. */
@Component
public class PasswordResetTokenGenerator {
    private static final int TOKEN_BYTES = 32;
    private final SecureRandom secureRandom;

    public PasswordResetTokenGenerator() {
        this(new SecureRandom());
    }

    PasswordResetTokenGenerator(SecureRandom secureRandom) {
        this.secureRandom = Objects.requireNonNull(secureRandom, "secureRandom is required");
    }

    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
