package com.ikal.ops.accounting;

import static org.assertj.core.api.Assertions.*;

import com.ikal.ops.accounting.domain.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class AccountingDomainTest {

    @Test
    void journalLinesRequireExactlyOnePositiveSide() {
        UUID company = UUID.randomUUID();
        UUID journal = UUID.randomUUID();
        UUID account = UUID.randomUUID();

        assertThatThrownBy(() -> new JournalLine(
                        company, journal, account, 1, null,
                        new BigDecimal("10.00"), new BigDecimal("1.00"), "SAR", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exactly one");
        assertThatThrownBy(() -> new JournalLine(
                        company, journal, account, 1, null,
                        BigDecimal.ZERO, BigDecimal.ZERO, "SAR", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void onlyBalancedPositiveJournalCanBePostedAndThenEconomicTotalsAreImmutable() {
        JournalEntry entry = journal();
        entry.setTotals(new BigDecimal("125.50"), new BigDecimal("125.50"));
        entry.post(UUID.randomUUID(), Instant.parse("2026-08-21T12:00:00Z"));

        assertThat(entry.getStatus()).isEqualTo(JournalStatus.POSTED);
        assertThatThrownBy(() -> entry.setTotals(BigDecimal.ONE, BigDecimal.ONE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("immutable");

        JournalEntry unbalanced = journal();
        unbalanced.setTotals(new BigDecimal("10.00"), new BigDecimal("9.00"));
        assertThatThrownBy(() -> unbalanced.post(UUID.randomUUID(), Instant.now()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("balanced");
    }

    @Test
    void sourceJournalsPreservePayrollFourDecimalPrecision() {
        JournalEntry entry = journal();
        entry.setTotals(new BigDecimal("1010.2345"), new BigDecimal("1010.2345"));
        entry.post(UUID.randomUUID(), Instant.parse("2026-08-21T12:00:00Z"));
        assertThat(entry.getTotalDebit()).isEqualByComparingTo("1010.2345");
        assertThat(entry.getTotalCredit()).isEqualByComparingTo("1010.2345");
        assertThatThrownBy(() -> entry.setTotals(BigDecimal.ONE, BigDecimal.ONE))
                .hasMessageContaining("immutable");
    }

    @Test
    void closedPeriodRequiresDifferentActorAndReasonToReopen() {
        UUID closer = UUID.randomUUID();
        AccountingPeriod period = new AccountingPeriod(
                UUID.randomUUID(), UUID.randomUUID(), "2026-08",
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31));
        period.close(closer, Instant.parse("2026-09-01T00:00:00Z"));

        assertThatThrownBy(() -> period.reopen(closer, Instant.now(), "correction"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("different approver");
        period.reopen(UUID.randomUUID(), Instant.now(), "approved correction window");
        assertThat(period.getStatus()).isEqualTo(AccountingPeriodStatus.OPEN);
        assertThat(period.getReopenReason()).isEqualTo("approved correction window");
    }

    private static JournalEntry journal() {
        return new JournalEntry(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "JE-001",
                LocalDate.of(2026, 8, 21), "SAR", "MANUAL", null, null, "Accrual");
    }
}
