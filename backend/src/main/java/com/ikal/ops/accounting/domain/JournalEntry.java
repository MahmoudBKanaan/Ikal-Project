package com.ikal.ops.accounting.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "journal_entries")
public class JournalEntry extends IkalScopedEntity {
    @Column(name = "legal_entity_id", nullable = false, updatable = false) private UUID legalEntityId;
    @Column(name = "accounting_period_id", nullable = false) private UUID periodId;
    @Column(name = "entry_number", nullable = false, length = 100) private String entryNumber;
    @Column(name = "entry_date", nullable = false) private LocalDate entryDate;
    @Column(name = "currency", nullable = false, length = 3) private String currency;
    @Column(name = "source_type", nullable = false, length = 80) private String sourceType;
    @Column(name = "source_id") private UUID sourceId;
    @Column(name = "reference") private String reference;
    @Column(name = "description", nullable = false, length = 2000) private String description;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 20) private JournalStatus status;
    @Column(name = "total_debit", nullable = false, precision = 19, scale = 4) private BigDecimal totalDebit;
    @Column(name = "total_credit", nullable = false, precision = 19, scale = 4) private BigDecimal totalCredit;
    @Column(name = "posted_by") private UUID postedBy;
    @Column(name = "posted_at") private Instant postedAt;
    @Column(name = "reversal_of_journal_id") private UUID reversalOfJournalId;
    @Column(name = "reversed_by_journal_id") private UUID reversedByJournalId;
    @Column(name = "reversal_reason", length = 1000) private String reversalReason;

    protected JournalEntry() {}

    public JournalEntry(UUID company, UUID legal, UUID period, String number, LocalDate date,
            String currency, String sourceType, UUID sourceId, String reference, String description) {
        super(company);
        legalEntityId = Objects.requireNonNull(legal);
        periodId = Objects.requireNonNull(period);
        entryNumber = ChartOfAccount.code(number);
        entryDate = Objects.requireNonNull(date);
        this.currency = currency(currency);
        this.sourceType = ChartOfAccount.text(sourceType, "sourceType").toUpperCase(Locale.ROOT);
        this.sourceId = sourceId;
        this.reference = optional(reference);
        this.description = ChartOfAccount.text(description, "description");
        status = JournalStatus.DRAFT;
        totalDebit = BigDecimal.ZERO.setScale(4);
        totalCredit = BigDecimal.ZERO.setScale(4);
    }

    public void setTotals(BigDecimal debit, BigDecimal credit) {
        if (status != JournalStatus.DRAFT) throw new IllegalStateException("posted journal is immutable");
        totalDebit = money(debit);
        totalCredit = money(credit);
    }
    public void markAsReversal(UUID original, String reason) {
        if (status != JournalStatus.DRAFT) throw new IllegalStateException("journal is not draft");
        reversalOfJournalId = Objects.requireNonNull(original);
        reversalReason = ChartOfAccount.text(reason, "reason");
    }
    public void post(UUID actor, Instant at) {
        if (status != JournalStatus.DRAFT) throw new IllegalStateException("journal is not draft");
        if (totalDebit.signum() <= 0 || totalDebit.compareTo(totalCredit) != 0) {
            throw new IllegalStateException("journal is not balanced");
        }
        status = JournalStatus.POSTED;
        postedBy = actor;
        postedAt = at;
    }
    public void markReversed(UUID reversalId, String reason) {
        if (status != JournalStatus.POSTED) throw new IllegalStateException("only posted journals can be reversed");
        status = JournalStatus.REVERSED;
        reversedByJournalId = Objects.requireNonNull(reversalId);
        reversalReason = ChartOfAccount.text(reason, "reason");
    }
    public static BigDecimal money(BigDecimal value) {
        if (value == null || value.signum() < 0) throw new IllegalArgumentException("money amount is invalid");
        return value.setScale(4, RoundingMode.UNNECESSARY);
    }
    private static String currency(String value) {
        String normalized = ChartOfAccount.text(value, "currency").toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z]{3}")) throw new IllegalArgumentException("currency is invalid");
        return normalized;
    }
    private static String optional(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    public UUID getLegalEntityId(){return legalEntityId;} public UUID getPeriodId(){return periodId;}
    public String getEntryNumber(){return entryNumber;} public LocalDate getEntryDate(){return entryDate;}
    public String getCurrency(){return currency;} public String getSourceType(){return sourceType;}
    public UUID getSourceId(){return sourceId;} public String getReference(){return reference;}
    public String getDescription(){return description;} public JournalStatus getStatus(){return status;}
    public BigDecimal getTotalDebit(){return totalDebit;} public BigDecimal getTotalCredit(){return totalCredit;}
    public UUID getPostedBy(){return postedBy;} public Instant getPostedAt(){return postedAt;}
    public UUID getReversalOfJournalId(){return reversalOfJournalId;}
    public UUID getReversedByJournalId(){return reversedByJournalId;}
    public String getReversalReason(){return reversalReason;}
}
