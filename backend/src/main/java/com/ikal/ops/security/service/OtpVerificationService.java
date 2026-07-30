package com.ikal.ops.security.service;

import com.ikal.ops.security.domain.OtpVerification;
import com.ikal.ops.security.domain.OtpStatus;
import com.ikal.ops.security.repository.OtpVerificationRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Issues and verifies OTP challenges without sending raw OTP values to persistence. */
@Service
public class OtpVerificationService {

    private final OtpVerificationRepository repository;
    private final OtpHashService hashService;

    public OtpVerificationService(OtpVerificationRepository repository, OtpHashService hashService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.hashService = Objects.requireNonNull(hashService, "hashService is required");
    }

    @Transactional
    public OtpVerification issue(
            String phone, String purpose, String rawOtp, Instant expiresAt, String ipAddress) {
        return issue(
                phone,
                purpose,
                rawOtp,
                expiresAt,
                ipAddress,
                OtpVerification.DEFAULT_MAX_ATTEMPTS);
    }

    @Transactional
    public OtpVerification issue(
            String phone,
            String purpose,
            String rawOtp,
            Instant expiresAt,
            String ipAddress,
            int maxAttempts) {
        String otpHash = hashService.hash(rawOtp);
        return repository.save(new OtpVerification(
                phone, purpose, otpHash, expiresAt, ipAddress, maxAttempts));
    }

    @Transactional
    public boolean verify(UUID verificationId, String rawOtp, Instant verifiedAt) {
        OtpVerification verification = repository.findLockedById(
                        Objects.requireNonNull(verificationId, "verificationId is required"))
                .orElseThrow(() -> new IllegalArgumentException("OTP verification is not registered"));
        Instant verificationTime = Objects.requireNonNull(verifiedAt, "verifiedAt is required");
        if (!verification.isPending()) {
            throw new IllegalStateException("OTP is not pending");
        }
        if (verification.isExpiredAt(verificationTime)) {
            verification.expire(verificationTime);
            repository.save(verification);
            return false;
        }
        boolean matches = hashService.matches(rawOtp, verification.getOtpHash());
        if (matches) {
            verification.verify(verificationTime);
        } else {
            verification.recordFailedAttempt();
        }
        repository.save(verification);
        return matches;
    }

    @Transactional(readOnly = true)
    public OtpVerification get(UUID verificationId) {
        return repository.findById(Objects.requireNonNull(verificationId, "verificationId is required"))
                .orElseThrow(() -> new IllegalArgumentException("OTP verification is not registered"));
    }

    @Transactional
    public int expirePending(Instant now) {
        Instant expirationTime = Objects.requireNonNull(now, "now is required");
        java.util.List<OtpVerification> expired =
                repository.findByStatusAndExpiresAtLessThanEqual(OtpStatus.PENDING, expirationTime);
        expired.forEach(verification -> verification.expire(expirationTime));
        repository.saveAll(expired);
        return expired.size();
    }
}
