package com.ikal.ops.security.integration;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpPasswordResetEmailSenderTest {
    @Test
    void sendsTheSingleUseCredentialOnlyToTheRequestedMailbox() {
        JavaMailSender sender = mock(JavaMailSender.class);
        SmtpPasswordResetEmailSender resetSender =
                new SmtpPasswordResetEmailSender(sender, "no-reply@ikal.test");

        resetSender.sendPasswordReset("user@example.test", "single-use-token");

        verify(sender).send(argThat((SimpleMailMessage message) ->
                "no-reply@ikal.test".equals(message.getFrom())
                        && message.getTo() != null
                        && message.getTo().length == 1
                        && "user@example.test".equals(message.getTo()[0])
                        && message.getText() != null
                        && message.getText().contains("single-use-token")));
    }
}
