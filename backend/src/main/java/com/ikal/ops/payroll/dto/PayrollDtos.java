package com.ikal.ops.payroll.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.accounting.domain.JournalEntry;
import com.ikal.ops.payroll.domain.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PayrollDtos {
    private PayrollDtos() {}

    public record SalaryProfileRequest(@NotNull UUID employeeId,
            @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
            @NotNull @DecimalMin("0.0000") @Digits(integer = 15, fraction = 4) BigDecimal baseSalary,
            @NotNull @DecimalMin("0.0000") @Digits(integer = 15, fraction = 4) BigDecimal allowances,
            @NotNull @DecimalMin("0.0000") @Digits(integer = 15, fraction = 4) BigDecimal deductions,
            @NotNull LocalDate effectiveFrom, LocalDate effectiveTo) {}

    public record SalaryProfileResponse(UUID id, UUID employeeId, String currency,
            BigDecimal baseSalary, BigDecimal allowances, BigDecimal deductions,
            LocalDate effectiveFrom, LocalDate effectiveTo, SalaryProfileStatus status) {
        public static SalaryProfileResponse from(SalaryProfile p) {
            return new SalaryProfileResponse(p.getId(), p.getEmployeeId(), p.getCurrency(),
                    p.getBaseSalary(), p.getAllowances(), p.getDeductions(),
                    p.getEffectiveFrom(), p.getEffectiveTo(), p.getStatus());
        }
    }

    public record PayrollRunRequest(@NotNull UUID legalEntityId,
            @NotNull LocalDate periodStart, @NotNull LocalDate periodEnd,
            @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}

    public record PayrollLineResponse(UUID id, UUID employeeId, UUID salaryProfileId,
            BigDecimal earnings, BigDecimal salaryDeductions, BigDecimal advanceDeductions,
            BigDecimal deductions, BigDecimal netAmount) {
        public static PayrollLineResponse from(PayrollRunLine line) {
            return new PayrollLineResponse(line.getId(), line.getEmployeeId(),
                    line.getSalaryProfileId(), line.getEarnings(), line.getSalaryDeductions(),
                    line.getAdvanceDeductions(), line.getDeductions(), line.getNetAmount());
        }
    }

    public record AccountingPostingResponse(UUID journalEntryId, String entryNumber,
            String status, BigDecimal totalDebit, BigDecimal totalCredit,
            String correctionGuidance, String reversalGuidance) {
        public static AccountingPostingResponse from(JournalEntry journal) {
            return new AccountingPostingResponse(journal.getId(), journal.getEntryNumber(),
                    journal.getStatus().name(), journal.getTotalDebit(), journal.getTotalCredit(),
                    "Never edit a posted payroll run. Correct salary or advance inputs in a future run.",
                    "If the accounting source posting is wrong, create and post a reasoned journal reversal, then create a replacement payroll run.");
        }
    }

    public record PayrollRunResponse(UUID id, UUID legalEntityId, LocalDate periodStart,
            LocalDate periodEnd, String currency, PayrollRunStatus status,
            BigDecimal grossTotal, BigDecimal deductionTotal, BigDecimal netTotal,
            UUID preparedBy, UUID calculatedBy, UUID submittedBy, UUID approvedBy,
            UUID postedBy, List<PayrollLineResponse> lines,
            AccountingPostingResponse accountingPosting) {
        public static PayrollRunResponse from(PayrollRun run, List<PayrollRunLine> lines,
                AccountingPostingResponse posting) {
            return new PayrollRunResponse(run.getId(), run.getLegalEntityId(), run.getPeriodStart(),
                    run.getPeriodEnd(), run.getCurrency(), run.getStatus(), run.getGrossTotal(),
                    run.getDeductionTotal(), run.getNetTotal(), run.getPreparedBy(),
                    run.getCalculatedBy(), run.getSubmittedBy(), run.getApprovedBy(),
                    run.getPostedBy(), lines.stream().map(PayrollLineResponse::from).toList(), posting);
        }
    }

    public record AdvanceRequest(@NotNull UUID employeeId,
            @NotNull @DecimalMin(value = "0.0001") @Digits(integer = 15, fraction = 4) BigDecimal amount,
            @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
            @NotBlank @Size(max = 1000) String reason,
            @Min(1) @Max(120) int repaymentMonths) {}

    public record AdvanceResponse(UUID id, UUID employeeId, BigDecimal amount, String currency,
            String reason, int repaymentMonths, BigDecimal scheduledInstallment,
            BigDecimal repaidAmount, BigDecimal remainingAmount, AdvancePaymentStatus status,
            UUID requestedBy, UUID approvedBy,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant approvedAt) {}

    public record EOSPreviewResponse(UUID employeeId, UUID salaryProfileId,
            LocalDate serviceStart, LocalDate serviceEnd, long serviceDays,
            BigDecimal baseSalary, BigDecimal resultAmount, String currency,
            boolean productionLegalReviewRequired) {}
    public record EOSCalculateRequest(@NotNull LocalDate serviceEnd) {}
    public record EOSResponse(UUID id, UUID employeeId, UUID salaryProfileId,
            LocalDate serviceStart, LocalDate serviceEnd, long serviceDays,
            BigDecimal baseSalary, BigDecimal resultAmount, String currency, EOSStatus status,
            UUID calculatedBy, @JsonFormat(shape = JsonFormat.Shape.STRING) Instant calculatedAt) {
        public static EOSResponse from(EndOfServiceCalculation value) {
            return new EOSResponse(value.getId(), value.getEmployeeId(), value.getSalaryProfileId(),
                    value.getServiceStart(), value.getServiceEnd(), value.getServiceDays(),
                    value.getBaseSalary(), value.getResultAmount(), value.getCurrency(),
                    value.getStatus(), value.getCalculatedBy(), value.getCalculatedAt());
        }
    }
}
