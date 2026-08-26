package com.ikal.ops.vat.repository;

import com.ikal.ops.vat.domain.TaxCode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaxCodeRepository extends JpaRepository<TaxCode, UUID> {
    List<TaxCode> findAllByLegalEntityIdAndDeletedAtIsNullOrderByCodeAsc(UUID legalEntityId);

    @Query("""
            select tax from TaxCode tax
            where tax.legalEntityId = :legalEntityId
              and tax.status = 'ACTIVE'
              and tax.deletedAt is null
              and tax.validFrom <= :onDate
              and (tax.validTo is null or tax.validTo >= :onDate)
            order by tax.rate desc
            """)
    List<TaxCode> findActiveOn(
            @Param("legalEntityId") UUID legalEntityId, @Param("onDate") LocalDate onDate);

    Optional<TaxCode> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsByLegalEntityIdAndCodeAndDeletedAtIsNull(UUID legalEntityId, String code);
}
