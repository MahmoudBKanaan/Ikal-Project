package com.ikal.ops.support.jpa;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface JpaCompanySmokeRepository extends JpaRepository<JpaCompanySmokeEntity, UUID> {
}
