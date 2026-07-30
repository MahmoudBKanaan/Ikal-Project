package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.PasswordCredential;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PasswordCredentialRepository extends JpaRepository<PasswordCredential, UUID> {
}
