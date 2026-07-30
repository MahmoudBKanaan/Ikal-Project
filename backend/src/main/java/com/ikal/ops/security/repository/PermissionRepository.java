package com.ikal.ops.security.repository;

import com.ikal.ops.security.domain.Permission;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    Optional<Permission> findByCode(String code);

    List<Permission> findByDomainAndResource(String domain, String resource);

    List<Permission> findAllByDeletedAtIsNullOrderByCodeAsc();

    List<Permission> findByDomainAndResourceAndDeletedAtIsNullOrderByCodeAsc(String domain, String resource);
}
