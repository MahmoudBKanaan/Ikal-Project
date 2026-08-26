package com.ikal.ops.payroll.service;

import static com.ikal.ops.payroll.dto.PayrollDtos.*;

import com.ikal.ops.accounting.domain.*;
import com.ikal.ops.accounting.repository.*;
import com.ikal.ops.audit.*;
import com.ikal.ops.common.exception.*;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.payroll.domain.*;
import com.ikal.ops.payroll.repository.*;
import com.ikal.ops.security.*;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class PayrollService {
    private static final String READ = "payroll.read";
    private static final String MANAGE = "payroll.manage";
    private static final String APPROVE = "payroll.approve";
    private static final List<String> READ_PERMISSIONS = List.of(
            READ, MANAGE, APPROVE, "payroll.run.read", "payroll.salary_profile.read",
            "payroll.advance.read", "payroll.end_of_service.calculate");
    private static final String PAYROLL_EXPENSE = "PAYROLL_EXPENSE";
    private static final String PAYROLL_PAYABLE = "PAYROLL_PAYABLE";
    private static final String PAYROLL_DEDUCTIONS_PAYABLE = "PAYROLL_DEDUCTIONS_PAYABLE";

    private final SalaryProfileRepository profiles;
    private final PayrollRunRepository runs;
    private final PayrollRunLineRepository lines;
    private final AdvancePaymentRequestRepository advances;
    private final AdvanceRepaymentRepository repayments;
    private final EndOfServiceCalculationRepository eos;
    private final PayrollCommandReceiptRepository receipts;
    private final EmployeeRepository employees;
    private final PermissionService permissions;
    private final AuditService audit;
    private final OutboxEventRepository outbox;
    private final AccountingPeriodRepository periods;
    private final ChartOfAccountRepository accounts;
    private final JournalEntryRepository journals;
    private final JournalLineRepository journalLines;
    private final Clock clock;

    public PayrollService(SalaryProfileRepository profiles, PayrollRunRepository runs,
            PayrollRunLineRepository lines, AdvancePaymentRequestRepository advances,
            AdvanceRepaymentRepository repayments, EndOfServiceCalculationRepository eos,
            PayrollCommandReceiptRepository receipts, EmployeeRepository employees,
            PermissionService permissions, AuditService audit, OutboxEventRepository outbox,
            AccountingPeriodRepository periods, ChartOfAccountRepository accounts,
            JournalEntryRepository journals, JournalLineRepository journalLines, Clock clock) {
        this.profiles = profiles;
        this.runs = runs;
        this.lines = lines;
        this.advances = advances;
        this.repayments = repayments;
        this.eos = eos;
        this.receipts = receipts;
        this.employees = employees;
        this.permissions = permissions;
        this.audit = audit;
        this.outbox = outbox;
        this.periods = periods;
        this.accounts = accounts;
        this.journals = journals;
        this.journalLines = journalLines;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SalaryProfileResponse> salaryProfiles(CurrentUser user) {
        read(user);
        return profiles.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEffectiveFromDesc(
                user.ikalCompanyId()).stream().map(SalaryProfileResponse::from).toList();
    }

    /** Caller must first apply an employee exact-scope payroll permission guard. */
    @Transactional(readOnly = true)
    public List<SalaryProfileResponse> salaryProfilesForEmployee(UUID employeeId, CurrentUser user) {
        employee(employeeId, user);
        read(user);
        return profiles.findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByEffectiveFromDesc(
                user.ikalCompanyId(), employeeId).stream().map(SalaryProfileResponse::from).toList();
    }

    @Transactional
    public SalaryProfileResponse createProfile(SalaryProfileRequest command, String key,
            CurrentUser user) {
        manage(user);
        employee(command.employeeId(), user);
        String fingerprint = fp("salary-create", command);
        UUID replay = replay(user, key, "salary-create", fingerprint);
        if (replay != null) return SalaryProfileResponse.from(profile(replay, user));
        requireNoSalaryOverlap(user.ikalCompanyId(), command.employeeId(),
                command.effectiveFrom(), command.effectiveTo(), null);
        SalaryProfile value = new SalaryProfile(user.ikalCompanyId(), command.employeeId(),
                command.currency(), command.baseSalary(), command.allowances(),
                command.deductions(), command.effectiveFrom(), command.effectiveTo(), today());
        value.markCreated(user.userId());
        profiles.save(value);
        record(user, "payroll.salary_profile.created", "SALARY_PROFILE", value.getId());
        receipt(user, key, "salary-create", fingerprint, value.getId());
        return SalaryProfileResponse.from(value);
    }

    @Transactional
    public SalaryProfileResponse updateProfile(UUID id, SalaryProfileRequest command,
            String key, CurrentUser user) {
        manage(user);
        String fingerprint = fp("salary-update:" + id, command);
        UUID replay = replay(user, key, "salary-update", fingerprint);
        SalaryProfile value = profile(replay == null ? id : replay, user);
        if (replay == null) {
            if (!value.getEmployeeId().equals(command.employeeId())) {
                throw new IllegalArgumentException("employeeId is immutable");
            }
            requireNoSalaryOverlap(user.ikalCompanyId(), command.employeeId(),
                    command.effectiveFrom(), command.effectiveTo(), id);
            value.update(command.currency(), command.baseSalary(), command.allowances(),
                    command.deductions(), command.effectiveFrom(), command.effectiveTo(), today());
            value.markUpdated(user.userId());
            profiles.save(value);
            record(user, "payroll.salary_profile.updated", "SALARY_PROFILE", id);
            receipt(user, key, "salary-update", fingerprint, id);
        }
        return SalaryProfileResponse.from(value);
    }

    @Transactional(readOnly = true)
    public List<PayrollRunResponse> payrollRuns(CurrentUser user) {
        read(user);
        return runs.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByPeriodStartDesc(
                user.ikalCompanyId()).stream().map(run -> response(run, user)).toList();
    }

    @Transactional(readOnly = true)
    public PayrollRunResponse payrollRun(UUID id, CurrentUser user) {
        read(user);
        return response(run(id, user), user);
    }

    @Transactional
    public PayrollRunResponse createRun(PayrollRunRequest command, String key, CurrentUser user) {
        manage(user);
        String fingerprint = fp("run-create", command);
        UUID replay = replay(user, key, "run-create", fingerprint);
        if (replay != null) return response(run(replay, user), user);
        PayrollRun value = new PayrollRun(user.ikalCompanyId(), command.legalEntityId(),
                command.periodStart(), command.periodEnd(), command.currency(), user.userId());
        value.markCreated(user.userId());
        runs.save(value);
        record(user, "payroll.run.created", "PAYROLL_RUN", value.getId());
        receipt(user, key, "run-create", fingerprint, value.getId());
        return response(value, user);
    }

    @Transactional
    public PayrollRunResponse calculate(UUID id, String key, CurrentUser user) {
        manage(user);
        String fingerprint = fp("run-calculate:" + id, id);
        UUID replay = replay(user, key, "run-calculate", fingerprint);
        PayrollRun run = run(replay == null ? id : replay, user);
        if (replay != null) return response(run, user);

        List<SalaryProfile> applicable = profiles.effective(user.ikalCompanyId(),
                        run.getPeriodEnd()).stream()
                .filter(profile -> profile.getCurrency().equals(run.getCurrency()))
                .filter(profile -> {
                    Employee employee = employee(profile.getEmployeeId(), user);
                    return run.getLegalEntityId().equals(employee.getLegalEntityId());
                }).toList();
        lines.deleteAllByPayrollRunIdAndIkalCompanyId(id, user.ikalCompanyId());
        repayments.deleteAllByPayrollRunIdAndIkalCompanyId(id, user.ikalCompanyId());

        List<PayrollRunLine> calculated = new ArrayList<>();
        for (SalaryProfile profile : applicable) {
            BigDecimal capacity = profile.getBaseSalary().add(profile.getAllowances())
                    .subtract(profile.getDeductions()).setScale(4, RoundingMode.UNNECESSARY);
            if (capacity.signum() < 0) {
                throw new IllegalStateException("salary deductions exceed earnings");
            }
            BigDecimal advanceTotal = zero();
            for (AdvancePaymentRequest advance : advances
                    .findAllByIkalCompanyIdAndEmployeeIdAndStatusAndDeletedAtIsNullOrderByCreatedAt(
                            user.ikalCompanyId(), profile.getEmployeeId(),
                            AdvancePaymentStatus.APPROVED)) {
                if (!advance.getCurrency().equals(run.getCurrency())) continue;
                BigDecimal repaid = repayments.repaidExcludingRun(advance.getId(), id)
                        .setScale(4, RoundingMode.UNNECESSARY);
                BigDecimal remaining = advance.getAmount().subtract(repaid);
                BigDecimal available = capacity.subtract(advanceTotal);
                if (remaining.signum() <= 0 || available.signum() <= 0) continue;
                BigDecimal installment = advance.scheduledInstallment()
                        .min(remaining).min(available).setScale(4, RoundingMode.UNNECESSARY);
                AdvanceRepayment repayment = new AdvanceRepayment(user.ikalCompanyId(),
                        advance.getId(), id, profile.getEmployeeId(), installment);
                repayment.markCreated(user.userId());
                repayments.save(repayment);
                advanceTotal = advanceTotal.add(installment);
            }
            PayrollRunLine line = new PayrollRunLine(user.ikalCompanyId(), id, profile, advanceTotal);
            line.markCreated(user.userId());
            calculated.add(line);
        }
        lines.saveAll(calculated);
        run.calculate(user.userId(), clock.instant(), calculated);
        run.markUpdated(user.userId());
        runs.save(run);
        record(user, "payroll.run.calculated", "PAYROLL_RUN", id);
        receipt(user, key, "run-calculate", fingerprint, id);
        return response(run, user);
    }

    @Transactional
    public PayrollRunResponse submit(UUID id, String key, CurrentUser user) {
        manage(user);
        return transition(id, key, user, "run-submit",
                run -> run.submit(user.userId(), clock.instant()), "submitted");
    }

    @Transactional
    public PayrollRunResponse approve(UUID id, String key, CurrentUser user) {
        approve(user);
        return transition(id, key, user, "run-approve",
                run -> run.approve(user.userId(), clock.instant()), "approved");
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public PayrollRunResponse post(UUID id, String key, CurrentUser user) {
        approve(user);
        String fingerprint = fp("run-post:" + id, id);
        UUID replay = replay(user, key, "run-post", fingerprint);
        PayrollRun run = run(replay == null ? id : replay, user);
        if (replay != null) return response(run, user);
        run.post(user.userId(), clock.instant());
        JournalEntry journal = postAccountingSource(run, user);
        run.attachJournal(journal.getId());
        settleRepaidAdvances(run, user);
        run.markUpdated(user.userId());
        runs.save(run);
        runs.flush();
        outbox.save(new OutboxEvent("PayrollRun", id, "Payroll.RunPosted",
                payload(id, run.getLegalEntityId(), journal.getId())));
        record(user, "payroll.run.posted", "PAYROLL_RUN", id);
        receipt(user, key, "run-post", fingerprint, id);
        return response(run, user);
    }

    @Transactional(readOnly = true)
    public List<AdvanceResponse> advanceRequests(CurrentUser user) {
        read(user);
        return advances.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                user.ikalCompanyId()).stream().map(this::advanceResponse).toList();
    }

    @Transactional
    public AdvanceResponse createAdvance(AdvanceRequest command, String key, CurrentUser user) {
        manage(user);
        employee(command.employeeId(), user);
        String fingerprint = fp("advance-create", command);
        UUID replay = replay(user, key, "advance-create", fingerprint);
        if (replay != null) return advanceResponse(advance(replay, user));
        AdvancePaymentRequest value = new AdvancePaymentRequest(user.ikalCompanyId(),
                command.employeeId(), command.amount(), command.currency(), command.reason(),
                command.repaymentMonths(), user.userId());
        value.markCreated(user.userId());
        advances.save(value);
        record(user, "payroll.advance.requested", "ADVANCE_PAYMENT_REQUEST", value.getId());
        receipt(user, key, "advance-create", fingerprint, value.getId());
        return advanceResponse(value);
    }

    @Transactional
    public AdvanceResponse approveAdvance(UUID id, String key, CurrentUser user) {
        approve(user);
        String fingerprint = fp("advance-approve:" + id, id);
        UUID replay = replay(user, key, "advance-approve", fingerprint);
        AdvancePaymentRequest value = advance(replay == null ? id : replay, user);
        if (replay == null) {
            value.approve(user.userId(), clock.instant());
            value.markUpdated(user.userId());
            advances.save(value);
            record(user, "payroll.advance.approved", "ADVANCE_PAYMENT_REQUEST", id);
            receipt(user, key, "advance-approve", fingerprint, id);
        }
        return advanceResponse(value);
    }

    @Transactional(readOnly = true)
    public List<EOSResponse> eosCalculations(CurrentUser user) {
        read(user);
        return eos.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCalculatedAtDesc(
                user.ikalCompanyId()).stream().map(EOSResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public EOSPreviewResponse eosPreview(UUID employeeId, LocalDate serviceEnd, CurrentUser user) {
        read(user);
        return preview(employeeId, serviceEnd == null ? today() : serviceEnd, user);
    }

    @Transactional
    public EOSResponse calculateEos(UUID employeeId, EOSCalculateRequest command,
            String key, CurrentUser user) {
        manage(user);
        String fingerprint = fp("eos-calculate:" + employeeId, command);
        UUID replay = replay(user, key, "eos-calculate", fingerprint);
        if (replay != null) {
            return EOSResponse.from(eos.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                    replay, user.ikalCompanyId()).orElseThrow(() -> missing("eos")));
        }
        EOSPreviewResponse preview = preview(employeeId, command.serviceEnd(), user);
        SalaryProfile salary = profile(preview.salaryProfileId(), user);
        EndOfServiceCalculation value = new EndOfServiceCalculation(user.ikalCompanyId(),
                employeeId, salary, preview.serviceStart(), preview.serviceEnd(),
                preview.serviceDays(), preview.resultAmount(), user.userId(), clock.instant());
        value.markCreated(user.userId());
        eos.save(value);
        record(user, "payroll.eos.calculated", "END_OF_SERVICE_CALCULATION", value.getId());
        receipt(user, key, "eos-calculate", fingerprint, value.getId());
        return EOSResponse.from(value);
    }

    private PayrollRunResponse transition(UUID id, String key, CurrentUser user, String operation,
            java.util.function.Consumer<PayrollRun> command, String event) {
        String fingerprint = fp(operation + ":" + id, id);
        UUID replay = replay(user, key, operation, fingerprint);
        PayrollRun run = run(replay == null ? id : replay, user);
        if (replay == null) {
            command.accept(run);
            run.markUpdated(user.userId());
            runs.save(run);
            record(user, "payroll.run." + event, "PAYROLL_RUN", id);
            receipt(user, key, operation, fingerprint, id);
        }
        return response(run, user);
    }

    private JournalEntry postAccountingSource(PayrollRun run, CurrentUser user) {
        Optional<JournalEntry> existing = journals
                .findByIkalCompanyIdAndSourceTypeAndSourceIdAndDeletedAtIsNull(
                        user.ikalCompanyId(), "PAYROLL_RUN", run.getId());
        if (existing.isPresent()) return existing.get();
        AccountingPeriod period = periods.findCovering(user.ikalCompanyId(),
                        run.getLegalEntityId(), run.getPeriodEnd()).stream()
                .filter(value -> value.getStatus() == AccountingPeriodStatus.OPEN)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "payroll posting requires an open accounting period covering periodEnd"));
        ChartOfAccount expense = account(run, PAYROLL_EXPENSE);
        ChartOfAccount payable = account(run, PAYROLL_PAYABLE);
        ChartOfAccount deductionsPayable = run.getDeductionTotal().signum() == 0
                ? null : account(run, PAYROLL_DEDUCTIONS_PAYABLE);
        String number = ("PAYROLL-" + run.getPeriodEnd() + "-"
                + run.getId().toString().substring(0, 8)).toUpperCase(Locale.ROOT);
        JournalEntry journal = new JournalEntry(user.ikalCompanyId(), run.getLegalEntityId(),
                period.getId(), number, run.getPeriodEnd(), run.getCurrency(), "PAYROLL_RUN",
                run.getId(), run.getId().toString(), "Payroll source posting " + run.getPeriodStart()
                        + " to " + run.getPeriodEnd());
        journal.markCreated(user.userId());
        journals.save(journal);
        int lineNumber = 1;
        List<JournalLine> values = new ArrayList<>();
        values.add(journalLine(run, journal, expense, lineNumber++, run.getGrossTotal(), zero(), user));
        if (deductionsPayable != null) {
            values.add(journalLine(run, journal, deductionsPayable, lineNumber++,
                    zero(), run.getDeductionTotal(), user));
        }
        if (run.getNetTotal().signum() > 0) {
            values.add(journalLine(run, journal, payable, lineNumber,
                    zero(), run.getNetTotal(), user));
        }
        if (values.size() < 2) throw new IllegalStateException("payroll source journal has no payable credit");
        journalLines.saveAll(values);
        journal.setTotals(run.getGrossTotal(), run.getGrossTotal());
        journal.post(user.userId(), clock.instant());
        journal.markUpdated(user.userId());
        journals.save(journal);
        journals.flush();
        record(user, "accounting.payroll_source.posted", "JOURNAL_ENTRY", journal.getId());
        return journal;
    }

    private void settleRepaidAdvances(PayrollRun run, CurrentUser user) {
        for (AdvanceRepayment repayment : repayments
                .findAllByPayrollRunIdAndIkalCompanyIdAndDeletedAtIsNull(
                        run.getId(), user.ikalCompanyId())) {
            AdvancePaymentRequest advance = advance(repayment.getAdvanceId(), user);
            if (advance.getStatus() == AdvancePaymentStatus.APPROVED
                    && repayments.repaid(advance.getId()).compareTo(advance.getAmount()) >= 0) {
                advance.markPaid();
                advance.markUpdated(user.userId());
                advances.save(advance);
                record(user, "payroll.advance.paid", "ADVANCE_PAYMENT_REQUEST", advance.getId());
            }
        }
    }

    private JournalLine journalLine(PayrollRun run, JournalEntry journal, ChartOfAccount account,
            int lineNumber, BigDecimal debit, BigDecimal credit, CurrentUser user) {
        JournalLine line = new JournalLine(user.ikalCompanyId(), journal.getId(), account.getId(),
                lineNumber, "Payroll run " + run.getId(), debit, credit, run.getCurrency(),
                "{\"legalEntityId\":\"" + run.getLegalEntityId() + "\",\"payrollRunId\":\""
                        + run.getId() + "\"}");
        line.markCreated(user.userId());
        return line;
    }

    private ChartOfAccount account(PayrollRun run, String code) {
        ChartOfAccount account = accounts
                .findByIkalCompanyIdAndLegalEntityIdAndCodeAndDeletedAtIsNull(
                        run.getIkalCompanyId(), run.getLegalEntityId(), code)
                .orElseThrow(() -> new IllegalStateException(
                        "payroll accounting account " + code + " is not configured"));
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("payroll accounting account " + code + " is inactive");
        }
        return account;
    }

    private EOSPreviewResponse preview(UUID employeeId, LocalDate end, CurrentUser user) {
        Employee employee = employee(employeeId, user);
        if (end.isBefore(employee.getHireDate())) {
            throw new IllegalArgumentException("serviceEnd cannot precede hireDate");
        }
        SalaryProfile profile = profiles.effectiveForEmployee(user.ikalCompanyId(), employeeId, end)
                .stream().findFirst().orElseThrow(() -> missing("salary_profile"));
        EndOfServiceCalculator.Result simulation = EndOfServiceCalculator.simulate(
                employee.getHireDate(), end, profile.getBaseSalary());
        return new EOSPreviewResponse(employeeId, profile.getId(), employee.getHireDate(), end,
                simulation.serviceDays(), profile.getBaseSalary(), simulation.amount(),
                profile.getCurrency(), true);
    }

    private PayrollRunResponse response(PayrollRun run, CurrentUser user) {
        AccountingPostingResponse posting = run.getJournalEntryId() == null ? null
                : journals.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        run.getJournalEntryId(), user.ikalCompanyId())
                .map(AccountingPostingResponse::from).orElse(null);
        return PayrollRunResponse.from(run,
                lines.findAllByPayrollRunIdAndIkalCompanyIdAndDeletedAtIsNullOrderByEmployeeId(
                        run.getId(), user.ikalCompanyId()), posting);
    }

    private AdvanceResponse advanceResponse(AdvancePaymentRequest value) {
        BigDecimal repaid = repayments.repaid(value.getId()).setScale(4, RoundingMode.UNNECESSARY);
        return new AdvanceResponse(value.getId(), value.getEmployeeId(), value.getAmount(),
                value.getCurrency(), value.getReason(), value.getRepaymentMonths(),
                value.scheduledInstallment(), repaid, value.getAmount().subtract(repaid)
                        .max(BigDecimal.ZERO).setScale(4, RoundingMode.UNNECESSARY),
                value.getStatus(), value.getRequestedBy(), value.getApprovedBy(),
                value.getApprovedAt());
    }

    private SalaryProfile profile(UUID id, CurrentUser user) {
        return profiles.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .orElseThrow(() -> missing("salary_profile"));
    }
    private PayrollRun run(UUID id, CurrentUser user) {
        return runs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .orElseThrow(() -> missing("payroll_run"));
    }
    private AdvancePaymentRequest advance(UUID id, CurrentUser user) {
        return advances.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .orElseThrow(() -> missing("advance"));
    }
    private Employee employee(UUID id, CurrentUser user) {
        return employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .orElseThrow(() -> missing("employee"));
    }

    private void read(CurrentUser user) {
        RequiredScope scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        if (READ_PERMISSIONS.stream().noneMatch(
                permission -> permissions.hasPermission(user, permission, scope))) {
            throw new AccessDeniedException("payroll read permission required");
        }
    }
    private void manage(CurrentUser user) {
        permissions.require(user, MANAGE, RequiredScope.ikalCompany(user.ikalCompanyId()));
    }
    private void approve(CurrentUser user) {
        permissions.require(user, APPROVE, RequiredScope.ikalCompany(user.ikalCompanyId()));
    }
    private void record(CurrentUser user, String action, String type, UUID id) {
        audit.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(), action, type, id));
    }
    private LocalDate today() { return LocalDate.now(clock); }
    private static BigDecimal zero() { return BigDecimal.ZERO.setScale(4); }

    private void requireNoSalaryOverlap(UUID companyId, UUID employeeId, LocalDate from,
            LocalDate to, UUID excludedId) {
        boolean overlap = profiles
                .findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByEffectiveFromDesc(
                        companyId, employeeId).stream()
                .filter(existing -> excludedId == null || !excludedId.equals(existing.getId()))
                .anyMatch(existing -> !existing.getEffectiveFrom()
                        .isAfter(to == null ? LocalDate.MAX : to)
                        && !from.isAfter(existing.getEffectiveTo() == null
                                ? LocalDate.MAX : existing.getEffectiveTo()));
        if (overlap) throw new IllegalStateException(
                "salary profile effective dates overlap an existing profile");
    }

    private UUID replay(CurrentUser user, String key, String operation, String fingerprint) {
        String safe = key(key);
        return receipts.find(user.ikalCompanyId(), safe).map(receipt -> {
            if (!receipt.getOperation().equals(operation)
                    || !receipt.getFingerprint().equals(fingerprint)) {
                throw new IllegalStateException(
                        "Idempotency-Key was reused with a different payroll command");
            }
            return receipt.getResourceId();
        }).orElse(null);
    }
    private void receipt(CurrentUser user, String key, String operation,
            String fingerprint, UUID id) {
        receipts.save(new PayrollCommandReceipt(user.ikalCompanyId(), key(key), operation,
                fingerprint, id, clock.instant()));
    }
    private static String key(String value) {
        if (value == null || !value.trim().matches("[A-Za-z0-9._:-]{8,128}")) {
            throw new IllegalArgumentException(
                    "Idempotency-Key is required and must be 8-128 safe characters");
        }
        return value.trim();
    }
    private static String fp(String operation, Object command) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(
                    (operation + "|" + Objects.toString(command, ""))
                            .getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }
    private static String payload(UUID id, UUID legalEntityId, UUID journalId) {
        return "{\"payrollRunId\":\"" + id + "\",\"legalEntityId\":\""
                + legalEntityId + "\",\"journalEntryId\":\"" + journalId + "\"}";
    }
    private static NotFoundOrAccessDeniedException missing(String resource) {
        return NotFoundOrAccessDeniedException.forResource(resource);
    }
}
