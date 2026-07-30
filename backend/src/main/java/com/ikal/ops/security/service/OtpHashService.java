package com.ikal.ops.security.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Salted one-way hashing boundary for low-entropy OTP values. */
@Service
public class OtpHashService {

    static final int BCRYPT_STRENGTH = 10;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(BCRYPT_STRENGTH);

    public String hash(String rawOtp) {
        return encoder.encode(requireRawOtp(rawOtp));
    }

    public boolean matches(String rawOtp, String encodedOtpHash) {
        if (!StringUtils.hasText(encodedOtpHash) || !encodedOtpHash.matches("^\\$2[aby]\\$.*")) {
            return false;
        }
        return encoder.matches(requireRawOtp(rawOtp), encodedOtpHash);
    }

    private static String requireRawOtp(String rawOtp) {
        if (!StringUtils.hasText(rawOtp)) {
            throw new IllegalArgumentException("rawOtp is required");
        }
        return rawOtp;
    }
}
