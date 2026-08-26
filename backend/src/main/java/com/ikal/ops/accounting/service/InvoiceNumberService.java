package com.ikal.ops.accounting.service;

import com.ikal.ops.accounting.domain.InvoiceNumberSequence;
import com.ikal.ops.accounting.domain.InvoiceType;
import com.ikal.ops.accounting.repository.InvoiceNumberSequenceRepository;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Concurrency-safe invoice numbering scoped to legal entity, document type, and Riyadh year.
 *
 * <p>Gaps may occur if a transaction increments the sequence and later rolls back after a
 * later transaction has already taken a higher value. Numbers are never reused. Development
 * numbers are prefixed {@code SIM-} so they cannot be confused with production numbers.
 */
@Service
public class InvoiceNumberService {
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");

    private final InvoiceNumberSequenceRepository sequences;

    public InvoiceNumberService(InvoiceNumberSequenceRepository sequences) {
        this.sequences = Objects.requireNonNull(sequences, "sequences is required");
    }

    @Transactional
    public IssuedNumber next(UUID legalEntityId, InvoiceType type, boolean simulation, ZonedDateTime issuedAt) {
        Objects.requireNonNull(legalEntityId, "legalEntityId is required");
        Objects.requireNonNull(type, "type is required");
        ZonedDateTime riyadh = issuedAt.withZoneSameInstant(RIYADH);
        int year = riyadh.getYear();
        InvoiceNumberSequence sequence = sequences.lock(legalEntityId, type.name(), year)
                .orElseGet(() -> sequences.saveAndFlush(
                        new InvoiceNumberSequence(legalEntityId, type.name(), year)));
        long value = sequence.nextValue();
        sequences.save(sequence);
        String number = "%s-%d-%06d".formatted(type.numberPrefix(simulation), year, value);
        return new IssuedNumber(number, value);
    }

    public record IssuedNumber(String invoiceNumber, long counter) {
    }
}
