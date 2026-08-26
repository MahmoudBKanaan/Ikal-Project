package com.ikal.ops.accounting;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class AccountingArchitectureTest {

    @Test
    void migrationEnforcesBalancedPostingAndImmutablePostedEntries() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/db/migration/V196__activate_accounting_ledger.sql"));

        assertThat(sql)
                .contains("CREATE TABLE chart_of_accounts")
                .contains("CREATE TABLE accounting_periods")
                .contains("CREATE TABLE journal_entries")
                .contains("CREATE TABLE journal_lines")
                .contains("debit_sum <> credit_sum")
                .contains("posted journals are immutable; create a reversal")
                .contains("CREATE VIEW general_ledger_entries")
                .doesNotContain("CREATE TABLE general_ledger_entries");
    }

    @Test
    void genericManagementDocumentsNoLongerOwnAccountingTruth() throws Exception {
        String controller = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/mgmt/api/IfmCompletenessController.java"));
        String service = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/mgmt/service/ManagementDocumentService.java"));

        assertThat(controller).doesNotContain("/accounting/accounts", "/accounting/periods",
                "/accounting/journals", "/accounting/ledger");
        assertThat(service).doesNotContain("\"ACCOUNT\"", "\"ACCOUNTING_PERIOD\"", "\"JOURNAL\"");
    }

    @Test
    void reconciliationCoversEveryRequiredOperationalSource() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/accounting/repository/AccountingSourcePostingRepository.java"));
        assertThat(source).contains("'ORDER'::text", "'PAYMENT'", "'PAYROLL_RUN'",
                "'GOODS_RECEIPT'", "AMOUNT_MISMATCH", "RECONCILED")
                .contains("e.source_type=s.source_type AND e.source_id=s.source_id");
    }
}
