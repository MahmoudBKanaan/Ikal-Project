package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.JournalLine;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GeneralLedgerRepository extends JpaRepository<JournalLine, UUID> {

    @Query(value = """
            SELECT legal_entity_id AS "legalEntityId",
                   journal_entry_id AS "journalEntryId",
                   entry_number AS "entryNumber",
                   entry_date AS "entryDate",
                   posted_at AS "postedAt",
                   journal_status AS "journalStatus",
                   journal_line_id AS "journalLineId",
                   line_number AS "lineNumber",
                   account_id AS "accountId",
                   account_code AS "accountCode",
                   account_name_en AS "accountNameEn",
                   account_name_ar AS "accountNameAr",
                   description,
                   debit,
                   credit,
                   currency,
                   dimensions_json AS "dimensionsJson",
                   running_balance AS "runningBalance"
            FROM general_ledger_entries
            WHERE ikal_company_id = :company
              AND (:legal IS NULL OR legal_entity_id = :legal)
              AND (:account IS NULL OR account_id = :account)
              AND (:fromDate IS NULL OR entry_date >= :fromDate)
              AND (:toDate IS NULL OR entry_date <= :toDate)
            ORDER BY entry_date, posted_at, journal_entry_id, line_number
            """, nativeQuery = true)
    List<LedgerEntryProjection> search(
            @Param("company") UUID company,
            @Param("legal") UUID legal,
            @Param("account") UUID account,
            @Param("fromDate") LocalDate from,
            @Param("toDate") LocalDate to);
}
