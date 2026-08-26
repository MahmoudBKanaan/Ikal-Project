package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.BiometricChallenge;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BiometricChallengeRepository extends JpaRepository<BiometricChallenge, UUID> {}
