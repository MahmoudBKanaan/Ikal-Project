package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.InvoiceNumberSequence;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoiceNumberSequenceRepository
        extends JpaRepository<InvoiceNumberSequence, InvoiceNumberSequence.Key> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select sequence from InvoiceNumberSequence sequence
            where sequence.legalEntityId = :legalEntityId
              and sequence.documentType = :documentType
              and sequence.year = :year
            """)
    Optional<InvoiceNumberSequence> lock(
            @Param("legalEntityId") UUID legalEntityId,
            @Param("documentType") String documentType,
            @Param("year") int year);
}
