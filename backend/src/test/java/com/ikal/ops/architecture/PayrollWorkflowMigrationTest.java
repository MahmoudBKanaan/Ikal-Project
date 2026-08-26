package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Guards the database invariants required by IFM-33. */
@Tag("unit")
class PayrollWorkflowMigrationTest {

    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V226__complete_payroll_workflows_and_accounting_posting.sql");

    @Test
    void shouldUseExactFourDecimalAmountsAndTrackAdvanceRepayments() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("NUMERIC(19,4)")
                .contains("salary_deductions NUMERIC(19,4)")
                .contains("advance_deductions NUMERIC(19,4)")
                .contains("CREATE TABLE payroll_advance_repayments")
                .contains("CONSTRAINT uq_payroll_advance_repayment UNIQUE(advance_id,payroll_run_id)");
    }

    @Test
    void shouldLinkEveryPostedRunToOneAccountingSource() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("journal_entry_id UUID REFERENCES journal_entries(id)")
                .contains("CHECK (status <> 'POSTED' OR journal_entry_id IS NOT NULL)")
                .contains("uq_journal_payroll_source")
                .contains("source_type='PAYROLL_RUN'")
                .contains("PAYROLL_EXPENSE")
                .contains("PAYROLL_PAYABLE")
                .contains("PAYROLL_DEDUCTIONS_PAYABLE");
    }

    @Test
    void shouldMakeSubmittedAndPostedPayrollImmutable() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("trg_payroll_run_posted_immutable")
                .contains("posted payroll is immutable; reverse its accounting journal")
                .contains("trg_payroll_lines_immutable")
                .contains("trg_payroll_repayments_immutable")
                .contains("run_status IN ('SUBMITTED','APPROVED','POSTED')");
    }
}
