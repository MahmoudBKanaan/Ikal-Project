package com.ikal.ops.security.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** One-way hashing boundary for high-entropy refresh-token values. */
@Service
public class RefreshTokenHashService {

    public String hash(String rawRefreshToken) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            throw new IllegalArgumentException("rawRefreshToken is required");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(rawRefreshToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
