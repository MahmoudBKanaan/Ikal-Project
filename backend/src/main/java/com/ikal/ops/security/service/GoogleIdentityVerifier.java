package com.ikal.ops.security.service;

public interface GoogleIdentityVerifier {
    GoogleIdentity verify(String rawIdToken);
}
