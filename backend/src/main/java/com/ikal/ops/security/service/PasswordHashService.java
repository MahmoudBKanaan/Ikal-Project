package com.ikal.ops.security.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Central BCrypt boundary. Raw passwords must never leave this service for persistence. */
@Service
public class PasswordHashService {

    static final int BCRYPT_STRENGTH = 12;
    private static final String BCRYPT_PREFIX_PATTERN = "^\\$2[aby]\\$.*";

    private final BCryptPasswordEncoder encoder;

    public PasswordHashService() {
        this.encoder = new BCryptPasswordEncoder(BCRYPT_STRENGTH);
    }

    public String hash(String rawPassword) {
        return encoder.encode(requireRawPassword(rawPassword));
    }

    public boolean matches(String rawPassword, String encodedPasswordHash) {
        if (!isBcryptHash(encodedPasswordHash)) {
            return false;
        }
        return encoder.matches(requireRawPassword(rawPassword), encodedPasswordHash);
    }

    public boolean needsRehash(String encodedPasswordHash) {
        if (!isBcryptHash(encodedPasswordHash)) {
            return true;
        }
        return encoder.upgradeEncoding(encodedPasswordHash);
    }

    private static String requireRawPassword(String rawPassword) {
        if (!StringUtils.hasText(rawPassword)) {
            throw new IllegalArgumentException("rawPassword is required");
        }
        return rawPassword;
    }

    private static boolean isBcryptHash(String encodedPasswordHash) {
        return StringUtils.hasText(encodedPasswordHash) && encodedPasswordHash.matches(BCRYPT_PREFIX_PATTERN);
    }
}
