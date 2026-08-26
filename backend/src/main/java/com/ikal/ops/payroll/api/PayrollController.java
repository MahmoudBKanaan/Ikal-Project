package com.ikal.ops.payroll.api;

import static com.ikal.ops.payroll.dto.PayrollDtos.*;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.payroll.service.PayrollService;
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
@RequestMapping("/api/v1/payroll")
public class PayrollController {
    private final PayrollService payroll;

    public PayrollController(PayrollService payroll) { this.payroll = payroll; }

    @GetMapping("/salary-profiles")
    @PreAuthorize("hasAnyAuthority('payroll.read','payroll.salary_profile.read','payroll.manage','payroll.approve')")
    @Operation(operationId = "searchSalaryProfiles")
    public ApiResponse<List<SalaryProfileResponse>> searchSalaryProfiles(CurrentUser user) {
        return ApiResponse.success(payroll.salaryProfiles(user));
    }

    @PostMapping("/salary-profiles")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('payroll.manage')")
    @Operation(operationId = "createSalaryProfile")
    public ApiResponse<SalaryProfileResponse> createSalaryProfile(@RequestHeader("Idempotency-Key") String key, @Valid @RequestBody SalaryProfileRequest request, CurrentUser user) {
        return ApiResponse.success(payroll.createProfile(request, key, user));
    }

    @PatchMapping("/salary-profiles/{id}")
    @PreAuthorize("hasAuthority('payroll.manage')")
    @Operation(operationId = "updateSalaryProfile")
    public ApiResponse<SalaryProfileResponse> updateSalaryProfile(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody SalaryProfileRequest request, CurrentUser user) {
        return ApiResponse.success(payroll.updateProfile(id, request, key, user));
    }

    @GetMapping("/runs")
    @PreAuthorize("hasAnyAuthority('payroll.read','payroll.run.read','payroll.manage','payroll.approve')")
    @Operation(operationId = "searchPayrollRuns")
    public ApiResponse<List<PayrollRunResponse>> searchPayrollRuns(CurrentUser user) {
        return ApiResponse.success(payroll.payrollRuns(user));
    }

    @PostMapping("/runs")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('payroll.manage')")
    @Operation(operationId = "createPayrollRun")
    public ApiResponse<PayrollRunResponse> createPayrollRun(@RequestHeader("Idempotency-Key") String key, @Valid @RequestBody PayrollRunRequest request, CurrentUser user) {
        return ApiResponse.success(payroll.createRun(request, key, user));
    }

    @GetMapping("/runs/{id}")
    @PreAuthorize("hasAnyAuthority('payroll.read','payroll.run.read','payroll.manage','payroll.approve')")
    @Operation(operationId = "getPayrollRun")
    public ApiResponse<PayrollRunResponse> getPayrollRun(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(payroll.payrollRun(id, user));
    }

    @PostMapping("/runs/{id}/calculate")
    @PreAuthorize("hasAuthority('payroll.manage')")
    @Operation(operationId = "calculatePayrollRun")
    public ApiResponse<PayrollRunResponse> calculatePayrollRun(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(payroll.calculate(id, key, user));
    }

    @PostMapping("/runs/{id}/submit")
    @PreAuthorize("hasAuthority('payroll.manage')")
    @Operation(operationId = "submitPayrollRun")
    public ApiResponse<PayrollRunResponse> submitPayrollRun(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(payroll.submit(id, key, user));
    }

    @PostMapping("/runs/{id}/approve")
    @PreAuthorize("hasAuthority('payroll.approve')")
    @Operation(operationId = "approvePayrollRun")
    public ApiResponse<PayrollRunResponse> approvePayrollRun(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(payroll.approve(id, key, user));
    }

    @PostMapping("/runs/{id}/post")
    @PreAuthorize("hasAuthority('payroll.approve')")
    @Operation(operationId = "postPayrollRun")
    public ApiResponse<PayrollRunResponse> postPayrollRun(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(payroll.post(id, key, user));
    }

    @GetMapping("/advances")
    @PreAuthorize("hasAnyAuthority('payroll.manage','payroll.approve')")
    @Operation(operationId = "searchAdvancePaymentRequests")
    public ApiResponse<List<AdvanceResponse>> searchAdvancePaymentRequests(CurrentUser user) {
        return ApiResponse.success(payroll.advanceRequests(user));
    }

    @PostMapping("/advances")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('payroll.manage')")
    @Operation(operationId = "createAdvancePaymentRequest")
    public ApiResponse<AdvanceResponse> createAdvancePaymentRequest(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody AdvanceRequest request,
            CurrentUser user) {
        return ApiResponse.success(payroll.createAdvance(request, key, user));
    }

    @PostMapping("/advances/{id}/approve")
    @PreAuthorize("hasAuthority('payroll.approve')")
    @Operation(operationId = "approveAdvancePaymentRequest")
    public ApiResponse<AdvanceResponse> approveAdvancePaymentRequest(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(payroll.approveAdvance(id, key, user));
    }

    @GetMapping("/eos")
    @PreAuthorize("hasAnyAuthority('payroll.read','payroll.end_of_service.calculate','payroll.manage','payroll.approve')")
    @Operation(operationId = "searchEndOfServiceCalculations")
    public ApiResponse<List<EOSResponse>> searchEndOfServiceCalculations(CurrentUser user) {
        return ApiResponse.success(payroll.eosCalculations(user));
    }

    @GetMapping("/eos/{employeeId}/preview")
    @PreAuthorize("hasAnyAuthority('payroll.read','payroll.end_of_service.calculate','payroll.manage','payroll.approve')")
    @Operation(operationId = "previewEndOfService")
    public ApiResponse<EOSPreviewResponse> previewEndOfService(@PathVariable UUID employeeId, @RequestParam(required = false) LocalDate serviceEnd, CurrentUser user) {
        return ApiResponse.success(payroll.eosPreview(employeeId, serviceEnd, user));
    }

    @PostMapping("/eos/{employeeId}/calculate")
    @PreAuthorize("hasAuthority('payroll.manage')")
    @Operation(operationId = "calculateEndOfService")
    public ApiResponse<EOSResponse> calculateEndOfService(@PathVariable UUID employeeId, @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody EOSCalculateRequest request, CurrentUser user) {
        return ApiResponse.success(payroll.calculateEos(employeeId, request, key, user));
    }
}
