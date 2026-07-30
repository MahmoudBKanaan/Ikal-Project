package com.ikal.ops.security.service;

/** Email-provider boundary. Implementations must never log or persist the raw reset token. */
public interface PasswordResetEmailSender {
    void sendPasswordReset(String email, String rawResetToken);
}
