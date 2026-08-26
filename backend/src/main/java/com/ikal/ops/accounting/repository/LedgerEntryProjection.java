package com.ikal.ops.accounting.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public interface LedgerEntryProjection {
    UUID getLegalEntityId();
    UUID getJournalEntryId();
    String getEntryNumber();
    LocalDate getEntryDate();
    Instant getPostedAt();
    String getJournalStatus();
    UUID getJournalLineId();
    Integer getLineNumber();
    UUID getAccountId();
    String getAccountCode();
    String getAccountNameEn();
    String getAccountNameAr();
    String getDescription();
    BigDecimal getDebit();
    BigDecimal getCredit();
    String getCurrency();
    String getDimensionsJson();
    BigDecimal getRunningBalance();
}
