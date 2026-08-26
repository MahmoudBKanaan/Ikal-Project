package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class PayrollArchitectureTest {
    @Test
    void payrollUsesDedicatedAggregatesInsteadOfManagementDocuments() throws Exception {
        Path root = Path.of("src", "main", "java", "com", "ikal", "ops");
        String controller = Files.readString(root.resolve("payroll/api/PayrollController.java"));
        String completeness = Files.readString(root.resolve("mgmt/api/IfmCompletenessController.java"));
        String service = Files.readString(root.resolve("payroll/service/PayrollService.java"));

        assertThat(controller).contains("/api/v1/payroll", "calculatePayrollRun",
                "approvePayrollRun", "postPayrollRun");
        assertThat(completeness).doesNotContain("/payroll/runs", "/payroll/salary-profiles",
                "/payroll/advances", "/payroll/eos");
        assertThat(service).contains("SalaryProfileRepository", "PayrollRunRepository",
                "PayrollRunLineRepository", "AdvancePaymentRequestRepository",
                "EndOfServiceCalculationRepository").doesNotContain("ManagementDocument");
    }

    @Test
    void payrollSchemaHasExactMoneyAndMakerCheckerColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V189__activate_payroll_domain.sql"));
        assertThat(migration).contains("NUMERIC(19,4)", "prepared_by", "submitted_by",
                "approved_by", "posted_by", "payroll_command_receipts");
    }
}
