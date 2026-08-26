package com.ikal.ops.accounting.api;

import static com.ikal.ops.accounting.dto.AccountingDtos.*;

import com.ikal.ops.accounting.service.AccountingService;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/accounting")
public class AccountingController {

    private final AccountingService accounting;

    public AccountingController(AccountingService accounting) {
        this.accounting = accounting;
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "searchChartOfAccounts")
    public ApiResponse<List<AccountResponse>> searchChartOfAccounts(CurrentUser user) {
        return ApiResponse.success(accounting.searchAccounts(user));
    }

    @GetMapping("/accounts/{id}")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "getChartOfAccount")
    public ApiResponse<AccountResponse> getChartOfAccount(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(accounting.getAccount(id, user));
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "createChartOfAccount")
    public ApiResponse<AccountResponse> createChartOfAccount(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody AccountRequest request,
            CurrentUser user) {
        return ApiResponse.success(accounting.createAccount(request, key, user));
    }

    @PatchMapping("/accounts/{id}")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "updateChartOfAccount")
    public ApiResponse<AccountResponse> updateChartOfAccount(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody AccountRequest request,
            CurrentUser user) {
        return ApiResponse.success(accounting.updateAccount(id, request, key, user));
    }

    @GetMapping("/periods")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "searchAccountingPeriods")
    public ApiResponse<List<PeriodResponse>> searchAccountingPeriods(CurrentUser user) {
        return ApiResponse.success(accounting.searchPeriods(user));
    }

    @GetMapping("/periods/{id}")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "getAccountingPeriod")
    public ApiResponse<PeriodResponse> getAccountingPeriod(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(accounting.getPeriod(id, user));
    }

    @PostMapping("/periods")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "createAccountingPeriod")
    public ApiResponse<PeriodResponse> createAccountingPeriod(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody PeriodRequest request,
            CurrentUser user) {
        return ApiResponse.success(accounting.createPeriod(request, key, user));
    }

    @PostMapping("/periods/{id}/close")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "closeAccountingPeriod")
    public ApiResponse<PeriodResponse> closeAccountingPeriod(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            CurrentUser user) {
        return ApiResponse.success(accounting.closePeriod(id, key, user));
    }

    @PostMapping("/periods/{id}/reopen")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "reopenAccountingPeriod")
    public ApiResponse<PeriodResponse> reopenAccountingPeriod(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ReopenPeriodRequest request,
            CurrentUser user) {
        return ApiResponse.success(accounting.reopenPeriod(id, request, key, user));
    }

    @GetMapping("/journals")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "searchJournalEntries")
    public ApiResponse<List<JournalResponse>> searchJournalEntries(CurrentUser user) {
        return ApiResponse.success(accounting.searchJournals(user));
    }

    @PostMapping("/journals")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "createJournalEntry")
    public ApiResponse<JournalResponse> createJournalEntry(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody JournalRequest request,
            CurrentUser user) {
        return ApiResponse.success(accounting.createJournal(request, key, user));
    }

    @GetMapping("/journals/{id}")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "getJournalEntry")
    public ApiResponse<JournalResponse> getJournalEntry(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(accounting.getJournal(id, user));
    }

    @PostMapping("/journals/{id}/post")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "postJournalEntry")
    public ApiResponse<JournalResponse> postJournalEntry(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            CurrentUser user) {
        return ApiResponse.success(accounting.postJournal(id, key, user));
    }

    @PostMapping("/journals/{id}/reverse")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "reverseJournalEntry")
    public ApiResponse<JournalResponse> reverseJournalEntry(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ReverseJournalRequest request,
            CurrentUser user) {
        return ApiResponse.success(accounting.reverseJournal(id, request, key, user));
    }

    @GetMapping("/ledger")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "getGeneralLedger")
    public ApiResponse<List<LedgerEntryResponse>> getGeneralLedger(
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID accountId,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            CurrentUser user) {
        return ApiResponse.success(accounting.ledger(legalEntityId, accountId, fromDate, toDate, user));
    }

    @GetMapping("/source-postings/reconciliation")
    @PreAuthorize("hasAuthority('accounting.manage')")
    @Operation(operationId = "reconcileAccountingSourcePostings")
    public ApiResponse<List<SourcePostingResponse>> reconcileAccountingSourcePostings(CurrentUser user) {
        return ApiResponse.success(accounting.reconcileSourcePostings(user));
    }
}
