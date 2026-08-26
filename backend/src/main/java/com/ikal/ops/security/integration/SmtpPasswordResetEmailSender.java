package com.ikal.ops.security.integration;

import com.ikal.ops.security.service.PasswordResetEmailSender;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Delivers reset credentials to the configured SMTP provider (Mailpit in local development). */
@Component
@ConditionalOnProperty(
        name = "ikal.auth.password-reset.email-delivery-enabled",
        havingValue = "true")
public final class SmtpPasswordResetEmailSender implements PasswordResetEmailSender {
    private final JavaMailSender mailSender;
    private final String from;

    public SmtpPasswordResetEmailSender(
            JavaMailSender mailSender,
            @Value("${ikal.auth.password-reset.email-from}") String from) {
        this.mailSender = Objects.requireNonNull(mailSender, "mailSender is required");
        this.from = Objects.requireNonNull(from, "from is required");
    }

    @Override
    public void sendPasswordReset(String email, String rawResetToken) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(Objects.requireNonNull(email, "email is required"));
        message.setSubject("Ikal password reset");
        message.setText("Use this single-use recovery token in the Ikal password-reset screen:\n\n"
                + Objects.requireNonNull(rawResetToken, "rawResetToken is required")
                + "\n\nIf you did not request this reset, ignore this message.");
        mailSender.send(message);
    }
}
