package com.ikal.ops.accounting;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class AccountingApiContractTest {

    private static final Path CONTROLLER = Path.of(
            "src/main/java/com/ikal/ops/accounting/api/AccountingController.java");

    @Test
    void exposesDedicatedAccountingAndSourceReconciliationOperationsWithStableIds() throws Exception {
        String source = Files.readString(CONTROLLER);
        List<String> operationIds = List.of(
                "searchChartOfAccounts", "createChartOfAccount", "updateChartOfAccount",
                "searchAccountingPeriods", "createAccountingPeriod", "closeAccountingPeriod",
                "reopenAccountingPeriod", "searchJournalEntries", "createJournalEntry",
                "getJournalEntry", "postJournalEntry", "reverseJournalEntry", "getGeneralLedger",
                "getChartOfAccount", "getAccountingPeriod", "reconcileAccountingSourcePostings");

        assertThat(source).contains("@RequestMapping(\"/api/v1/accounting\")");
        operationIds.forEach(id -> assertThat(source).contains("operationId = \"" + id + "\""));
        assertThat(source.split("hasAuthority\\('accounting.manage'\\)", -1)).hasSize(17);
    }

    @Test
    void allEightMutationsRequireIdempotencyKey() throws Exception {
        String source = Files.readString(CONTROLLER);
        assertThat(source.split("@RequestHeader\\(\"Idempotency-Key\"\\)", -1)).hasSize(9);
    }
}
