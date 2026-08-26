package com.ikal.ops.accounting.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Authoritative cross-domain projection used to prove that operational sources reached the ledger. */
@Repository
public class AccountingSourcePostingRepository {
    private final JdbcTemplate jdbc;

    public AccountingSourcePostingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<SourcePostingRow> search(UUID companyId) {
        return jdbc.query("""
                WITH sources AS (
                  SELECT 'ORDER'::text source_type, o.id source_id, o.legal_entity_id,
                         o.status source_status, o.id::text source_reference,
                         o.grand_total::numeric(19,4) source_amount, o.currency,
                         COALESCE(o.placed_at::date, o.created_at::date) source_date
                    FROM orders o
                   WHERE o.ikal_company_id=? AND o.deleted_at IS NULL
                     AND o.legal_entity_id IS NOT NULL AND o.status IN ('COMPLETED','REFUNDED')
                  UNION ALL
                  SELECT 'PAYMENT', p.id, o.legal_entity_id, p.status, COALESCE(p.provider_reference,p.id::text),
                         p.amount::numeric(19,4), p.currency, p.updated_at::date
                    FROM payments p JOIN orders o ON o.id=p.order_id
                   WHERE p.ikal_company_id=? AND p.deleted_at IS NULL AND o.deleted_at IS NULL
                     AND o.legal_entity_id IS NOT NULL
                     AND p.status IN ('CAPTURED','PARTIALLY_REFUNDED','REFUNDED')
                  UNION ALL
                  SELECT 'PAYROLL_RUN', r.id, r.legal_entity_id, r.status, r.id::text,
                         r.gross_total::numeric(19,4), r.currency, r.period_end
                    FROM payroll_runs r
                   WHERE r.ikal_company_id=? AND r.deleted_at IS NULL AND r.status='POSTED'
                  UNION ALL
                  SELECT 'GOODS_RECEIPT', gr.id, po.legal_entity_id, gr.status, gr.receipt_number,
                         SUM(ROUND(grl.quantity * pol.unit_price,2)
                           + ROUND(ROUND(grl.quantity * pol.unit_price,2) * pol.tax_rate / 100,2))::numeric(19,4),
                         po.currency, gr.received_at::date
                    FROM goods_receipts gr
                    JOIN purchase_orders po ON po.id=gr.purchase_order_id
                    JOIN goods_receipt_lines grl ON grl.goods_receipt_id=gr.id AND grl.deleted_at IS NULL
                    JOIN purchase_order_lines pol ON pol.id=grl.purchase_order_line_id AND pol.deleted_at IS NULL
                   WHERE gr.ikal_company_id=? AND gr.deleted_at IS NULL AND po.deleted_at IS NULL
                     AND gr.status='POSTED'
                   GROUP BY gr.id,po.legal_entity_id,gr.status,gr.receipt_number,po.currency,gr.received_at
                )
                SELECT s.*, j.id journal_id, j.status journal_status, j.total_debit, j.total_credit,
                       j.reversed_by_journal_id,
                       CASE
                         WHEN j.id IS NULL THEN 'MISSING'
                         WHEN j.total_debit<>j.total_credit OR j.total_debit<>s.source_amount THEN 'AMOUNT_MISMATCH'
                         WHEN j.status='REVERSED' THEN 'REVERSED'
                         WHEN j.status='POSTED' THEN 'RECONCILED'
                         ELSE 'UNPOSTED'
                       END reconciliation_status
                  FROM sources s
                  LEFT JOIN LATERAL (
                    SELECT e.* FROM journal_entries e
                     WHERE e.ikal_company_id=? AND e.source_type=s.source_type AND e.source_id=s.source_id
                       AND e.deleted_at IS NULL AND e.reversal_of_journal_id IS NULL
                     ORDER BY e.created_at DESC LIMIT 1
                  ) j ON true
                 ORDER BY s.source_date DESC,s.source_type,s.source_id
                """, (rs, row) -> new SourcePostingRow(
                        rs.getString("source_type"), rs.getObject("source_id", UUID.class),
                        rs.getObject("legal_entity_id", UUID.class), rs.getString("source_status"),
                        rs.getString("source_reference"), rs.getBigDecimal("source_amount"),
                        rs.getString("currency"), rs.getObject("source_date", LocalDate.class),
                        rs.getObject("journal_id", UUID.class), rs.getString("journal_status"),
                        rs.getBigDecimal("total_debit"), rs.getBigDecimal("total_credit"),
                        rs.getObject("reversed_by_journal_id", UUID.class),
                        rs.getString("reconciliation_status")),
                companyId, companyId, companyId, companyId, companyId);
    }

    public record SourcePostingRow(String sourceType, UUID sourceId, UUID legalEntityId,
            String sourceStatus, String sourceReference, BigDecimal sourceAmount, String currency,
            LocalDate sourceDate, UUID journalId, String journalStatus, BigDecimal totalDebit,
            BigDecimal totalCredit, UUID reversedByJournalId, String reconciliationStatus) {}
}
