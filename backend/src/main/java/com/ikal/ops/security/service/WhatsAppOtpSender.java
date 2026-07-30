package com.ikal.ops.security.service;

/** WhatsApp provider boundary. Implementations must never log or persist the raw OTP. */
public interface WhatsAppOtpSender {
    void sendLoginOtp(String normalizedSaudiPhone, String rawOtp);
}
