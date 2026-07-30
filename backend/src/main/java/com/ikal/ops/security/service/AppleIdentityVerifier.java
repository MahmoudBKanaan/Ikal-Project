package com.ikal.ops.security.service;

public interface AppleIdentityVerifier {
    AppleIdentity verify(String rawIdToken, String expectedNonce);
}
