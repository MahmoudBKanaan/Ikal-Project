package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.MfaEnrollment;
import com.ikal.ops.security.domain.MfaEnrollmentStatus;
import com.ikal.ops.security.domain.MfaMethod;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MfaEnrollmentRepository extends JpaRepository<MfaEnrollment, UUID> {
    List<MfaEnrollment> findByUserIdAndStatus(UUID userId, MfaEnrollmentStatus status);
    Optional<MfaEnrollment> findByUserIdAndMethodAndStatus(
            UUID userId, MfaMethod method, MfaEnrollmentStatus status);
}
