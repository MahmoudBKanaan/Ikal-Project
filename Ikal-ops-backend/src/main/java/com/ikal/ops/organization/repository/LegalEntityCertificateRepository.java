package com.ikal.ops.organization.repository;

import com.ikal.ops.organization.domain.CertificateType;
import com.ikal.ops.organization.domain.LegalEntityCertificate;
import com.ikal.ops.organization.domain.LegalEntityCertificateStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LegalEntityCertificateRepository extends JpaRepository<LegalEntityCertificate, UUID> {

    @Query("""
            select certificate
            from LegalEntityCertificate certificate
            where certificate.id = :id
              and certificate.deletedAt is null
            """)
    Optional<LegalEntityCertificate> findAccessibleById(@Param("id") UUID id);

    List<LegalEntityCertificate> findByLegalEntityIdAndDeletedAtIsNullOrderByExpiresAtAsc(UUID legalEntityId);

    List<LegalEntityCertificate> findByLegalEntityIdAndTypeAndStatusAndDeletedAtIsNullOrderByExpiresAtAsc(
            UUID legalEntityId,
            CertificateType type,
            LegalEntityCertificateStatus status);

    @Query("""
            select certificate
            from LegalEntityCertificate certificate
            where certificate.legalEntityId = :legalEntityId
              and certificate.deletedAt is null
              and certificate.expiresAt <= :expiresOnOrBefore
            order by certificate.expiresAt asc
            """)
    List<LegalEntityCertificate> findExpiringByLegalEntity(
            @Param("legalEntityId") UUID legalEntityId,
            @Param("expiresOnOrBefore") LocalDate expiresOnOrBefore);
}
