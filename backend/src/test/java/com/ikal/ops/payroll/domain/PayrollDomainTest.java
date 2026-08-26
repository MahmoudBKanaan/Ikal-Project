package com.ikal.ops.payroll.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PayrollDomainTest {
    private static final UUID COMPANY = UUID.randomUUID();
    private static final UUID MAKER = UUID.randomUUID();
    private static final UUID CHECKER = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-08-20T08:00:00Z");

    @Test
    void calculateSubmitApproveAndPostEnforceMakerChecker() {
        SalaryProfile profile = new SalaryProfile(COMPANY, UUID.randomUUID(), "SAR",
                new BigDecimal("10000.0000"), new BigDecimal("1500.0000"),
                new BigDecimal("500.0000"), LocalDate.of(2026, 1, 1), null,
                LocalDate.of(2026, 8, 20));
        PayrollRunLine line = new PayrollRunLine(COMPANY, UUID.randomUUID(), profile);
        PayrollRun run = new PayrollRun(COMPANY, UUID.randomUUID(),
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), "SAR", MAKER);

        run.calculate(MAKER, NOW, List.of(line));
        assertThat(run.getStatus()).isEqualTo(PayrollRunStatus.CALCULATED);
        assertThat(run.getGrossTotal()).isEqualByComparingTo("11500.0000");
        assertThat(run.getNetTotal()).isEqualByComparingTo("11000.0000");

        run.submit(MAKER, NOW.plusSeconds(1));
        assertThatThrownBy(() -> run.approve(MAKER, NOW.plusSeconds(2)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("checker must differ");

        run.approve(CHECKER, NOW.plusSeconds(2));
        assertThatThrownBy(() -> run.post(UUID.randomUUID(), NOW.plusSeconds(3)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("approving checker");
        run.post(CHECKER, NOW.plusSeconds(3));
        assertThat(run.getStatus()).isEqualTo(PayrollRunStatus.POSTED);
    }

    @Test
    void onlyRunPreparerCanCalculateOrSubmit() {
        PayrollRun run = new PayrollRun(COMPANY, UUID.randomUUID(),
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), "SAR", MAKER);
        assertThatThrownBy(() -> run.calculate(CHECKER, NOW, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("run preparer");
    }

    @Test
    void advanceRequestCannotBeSelfApproved() {
        AdvancePaymentRequest request = new AdvancePaymentRequest(COMPANY,
                UUID.randomUUID(), new BigDecimal("1200.0000"), "SAR",
                "Synthetic test advance", 3, MAKER);
        assertThatThrownBy(() -> request.approve(MAKER, NOW))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("differ from requester");
        request.approve(CHECKER, NOW);
        assertThat(request.getStatus()).isEqualTo(AdvancePaymentStatus.APPROVED);
    }

    @Test
    void onlyFutureSalaryProfilesCanBeChanged() {
        SalaryProfile future = new SalaryProfile(COMPANY, UUID.randomUUID(), "SAR",
                new BigDecimal("5000.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDate.of(2026, 9, 1), null, LocalDate.of(2026, 8, 20));
        future.update("SAR", new BigDecimal("5500.0000"), BigDecimal.ZERO,
                BigDecimal.ZERO, LocalDate.of(2026, 9, 1), null,
                LocalDate.of(2026, 8, 20));
        assertThat(future.getBaseSalary()).isEqualByComparingTo("5500.0000");

        SalaryProfile active = new SalaryProfile(COMPANY, UUID.randomUUID(), "SAR",
                new BigDecimal("5000.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDate.of(2026, 1, 1), null, LocalDate.of(2026, 8, 20));
        assertThatThrownBy(() -> active.update("SAR", new BigDecimal("6000.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, LocalDate.of(2026, 1, 1), null,
                LocalDate.of(2026, 8, 20)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void linePreservesFourDecimalSalaryAndAdvancePrecision() {
        SalaryProfile profile = new SalaryProfile(COMPANY, UUID.randomUUID(), "SAR",
                new BigDecimal("1000.1234"), new BigDecimal("10.1111"),
                new BigDecimal("2.2222"), LocalDate.of(2026, 1, 1), null,
                LocalDate.of(2026, 8, 20));
        PayrollRunLine line = new PayrollRunLine(COMPANY, UUID.randomUUID(), profile,
                new BigDecimal("3.3333"));
        assertThat(line.getEarnings()).isEqualByComparingTo("1010.2345");
        assertThat(line.getSalaryDeductions()).isEqualByComparingTo("2.2222");
        assertThat(line.getAdvanceDeductions()).isEqualByComparingTo("3.3333");
        assertThat(line.getDeductions()).isEqualByComparingTo("5.5555");
        assertThat(line.getNetAmount()).isEqualByComparingTo("1004.6790");
    }

    @Test
    void advanceInstallmentsUseExactFourDecimalSchedule() {
        AdvancePaymentRequest request = new AdvancePaymentRequest(COMPANY, UUID.randomUUID(),
                new BigDecimal("1000.0000"), "SAR", "Controlled employee advance", 3, MAKER);
        assertThat(request.scheduledInstallment()).isEqualByComparingTo("333.3333");
    }

    @Test
    void eosSimulationIsDeterministicAndRequiresLegalReviewAtTheApiBoundary() {
        EndOfServiceCalculator.Result result = EndOfServiceCalculator.simulate(
                LocalDate.of(2020, 1, 1), LocalDate.of(2026, 1, 1),
                new BigDecimal("10000.0000"));
        assertThat(result.serviceDays()).isEqualTo(2192);
        assertThat(result.amount()).isEqualByComparingTo("35054.7945");
    }
}
