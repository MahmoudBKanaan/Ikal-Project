package com.ikal.ops.accounting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "invoice_number_sequences")
@IdClass(InvoiceNumberSequence.Key.class)
public class InvoiceNumberSequence {
    @Id
    @Column(name = "legal_entity_id", nullable = false)
    private UUID legalEntityId;
    @Id
    @Column(name = "document_type", nullable = false, length = 40)
    private String documentType;
    @Id
    @Column(name = "year", nullable = false)
    private int year;
    @Column(name = "last_value", nullable = false)
    private long lastValue;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InvoiceNumberSequence() {
    }

    public InvoiceNumberSequence(UUID legalEntityId, String documentType, int year) {
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId is required");
        this.documentType = documentType;
        this.year = year;
        this.lastValue = 0;
        this.updatedAt = Instant.now();
    }

    public long nextValue() {
        this.lastValue = Math.addExact(this.lastValue, 1);
        this.updatedAt = Instant.now();
        return this.lastValue;
    }

    public UUID getLegalEntityId() { return legalEntityId; }
    public String getDocumentType() { return documentType; }
    public int getYear() { return year; }
    public long getLastValue() { return lastValue; }

    public static final class Key implements Serializable {
        private UUID legalEntityId;
        private String documentType;
        private int year;

        public Key() {
        }

        public Key(UUID legalEntityId, String documentType, int year) {
            this.legalEntityId = legalEntityId;
            this.documentType = documentType;
            this.year = year;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key key)) return false;
            return year == key.year
                    && Objects.equals(legalEntityId, key.legalEntityId)
                    && Objects.equals(documentType, key.documentType);
        }

        @Override
        public int hashCode() {
            return Objects.hash(legalEntityId, documentType, year);
        }
    }
}
