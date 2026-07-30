package com.ikal.ops.security.service;

/** Provider adapter boundary. Implementations must never log or persist the raw OTP. */
public interface SmsOtpSender {
    void sendLoginOtp(String normalizedSaudiPhone, String rawOtp);
}
