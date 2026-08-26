package com.ikal.ops.accounting.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;

@Entity
@Table(name = "journal_lines")
public class JournalLine extends IkalScopedEntity {
    @Column(name = "journal_entry_id", nullable = false, updatable = false) private UUID journalEntryId;
    @Column(name = "account_id", nullable = false, updatable = false) private UUID accountId;
    @Column(name = "line_number", nullable = false, updatable = false) private int lineNumber;
    @Column(name = "description", length = 1000, updatable = false) private String description;
    @Column(name = "debit", nullable = false, updatable = false, precision = 19, scale = 4) private BigDecimal debit;
    @Column(name = "credit", nullable = false, updatable = false, precision = 19, scale = 4) private BigDecimal credit;
    @Column(name = "currency", nullable = false, updatable = false, length = 3) private String currency;
    @Column(name = "dimensions_json", updatable = false) private String dimensionsJson;

    protected JournalLine() {}
    public JournalLine(UUID company, UUID journal, UUID account, int number, String description,
            BigDecimal debit, BigDecimal credit, String currency, String dimensions) {
        super(company);
        journalEntryId = Objects.requireNonNull(journal);
        accountId = Objects.requireNonNull(account);
        if (number < 1) throw new IllegalArgumentException("lineNumber must be positive");
        lineNumber = number;
        this.description = description == null || description.isBlank() ? null : description.trim();
        this.debit = JournalEntry.money(debit);
        this.credit = JournalEntry.money(credit);
        if ((this.debit.signum() > 0) == (this.credit.signum() > 0)) {
            throw new IllegalArgumentException("exactly one of debit or credit must be positive");
        }
        this.currency = ChartOfAccount.text(currency, "currency").toUpperCase(Locale.ROOT);
        dimensionsJson = dimensions;
    }
    public UUID getJournalEntryId(){return journalEntryId;} public UUID getAccountId(){return accountId;}
    public int getLineNumber(){return lineNumber;} public String getDescription(){return description;}
    public BigDecimal getDebit(){return debit;} public BigDecimal getCredit(){return credit;}
    public String getCurrency(){return currency;} public String getDimensionsJson(){return dimensionsJson;}
}
