package com.ikal.ops.platformorder.service;

public interface PlatformOrderWebhookSignatureVerifier {
    void verify(String provider, String suppliedSignature, byte[] body);
}
