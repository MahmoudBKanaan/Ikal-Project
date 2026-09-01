package com.ikal.ops.hr.api;

import static com.ikal.ops.hr.dto.HRWorkflowDtos.*;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.UnpagedManagementList;
import com.ikal.ops.hr.domain.OnboardingAction;
import com.ikal.ops.hr.dto.EmployeeDocumentResponse;
import com.ikal.ops.hr.dto.EmployeeCreationOrchestrationRequest;
import com.ikal.ops.hr.dto.OnboardingOrchestrationResponse;
import com.ikal.ops.hr.service.HRWorkflowService;
import com.ikal.ops.hr.service.OnboardingApplicationAcceptanceService;
import com.ikal.ops.hr.service.OnboardingEmployeeOrchestrationService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/hr")
public class HRWorkflowController {
    private final HRWorkflowService workflows;
    private final OnboardingApplicationAcceptanceService applicationAcceptance;
    private final OnboardingEmployeeOrchestrationService employeeOrchestration;
    public HRWorkflowController(
            HRWorkflowService workflows,
            OnboardingApplicationAcceptanceService applicationAcceptance,
            OnboardingEmployeeOrchestrationService employeeOrchestration) {
        this.workflows = workflows;
        this.applicationAcceptance = applicationAcceptance;
        this.employeeOrchestration = employeeOrchestration;
    }

    @GetMapping("/employees/{id}/assignments")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="listEmployeeAssignments")
    public ApiResponse<List<AssignmentResponse>> listEmployeeAssignments(@PathVariable UUID id, CurrentUser user) { return ApiResponse.success(workflows.listAssignments(id,user)); }

    @PostMapping("/employees/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="createEmployeeAssignment")
    public ApiResponse<AssignmentResponse> createEmployeeAssignment(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody AssignmentRequest request, CurrentUser user) { return ApiResponse.success(workflows.createAssignment(id,request,key,user)); }

    @PatchMapping("/assignments/{id}")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="updateEmployeeAssignment")
    public ApiResponse<AssignmentResponse> updateEmployeeAssignment(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody AssignmentRequest request, CurrentUser user) { return ApiResponse.success(workflows.updateAssignment(id,request,key,user)); }

    @PostMapping("/employee-documents/{id}/revoke")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="revokeEmployeeDocument")
    public ApiResponse<EmployeeDocumentResponse> revokeEmployeeDocument(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) { return ApiResponse.success(workflows.revokeDocument(id,key,user)); }

    @GetMapping("/requests/{id}")
    @PreAuthorize("hasAnyAuthority('hr.request.read','hr.request.manage')")
    @Operation(operationId="getHRRequest")
    public ApiResponse<HRRequestDetailResponse> getHRRequest(@PathVariable UUID id, CurrentUser user) { return ApiResponse.success(workflows.requestDetail(id,user)); }

    @PostMapping("/requests/{id}/messages")
    @PreAuthorize("hasAuthority('hr.request.manage')")
    @Operation(operationId="createHRRequestMessage")
    public ApiResponse<HRRequestDetailResponse> createHRRequestMessage(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, @Valid @RequestBody HRMessageRequest request, CurrentUser user) { return ApiResponse.success(workflows.addMessage(id,request,key,user)); }

    @GetMapping("/onboarding")
    @UnpagedManagementList
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="listOnboardingCases")
    public ApiResponse<List<OnboardingResponse>> listOnboardingCases(CurrentUser user) { return ApiResponse.success(workflows.listOnboarding(user)); }

    @PostMapping("/onboarding")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="createOnboardingCase")
    public ApiResponse<OnboardingResponse> createOnboardingCase(@RequestHeader("Idempotency-Key") String key, @Valid @RequestBody OnboardingRequest request, CurrentUser user) { return ApiResponse.success(workflows.createOnboarding(request,key,user)); }

    @GetMapping("/onboarding/{id}")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="getOnboardingCase")
    public ApiResponse<OnboardingResponse> getOnboardingCase(@PathVariable UUID id, CurrentUser user) { return ApiResponse.success(workflows.getOnboarding(id,user)); }

    @PostMapping("/onboarding/{id}/accept-application")
    @PreAuthorize("hasAuthority('hr.employee.manage') and hasAuthority('recruitment.application.manage')")
    @Operation(operationId="acceptOnboardingApplication")
    public ApiResponse<OnboardingResponse> acceptOnboardingApplication(
            @PathVariable UUID id,
            @RequestHeader(value="Accept-Language", defaultValue="en") String locale,
            CurrentUser user) {
        return ApiResponse.success(applicationAcceptance.accept(id, locale, user));
    }

    @PostMapping("/onboarding/{id}/employee-orchestration")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="orchestrateOnboardingEmployee")
    public ApiResponse<OnboardingOrchestrationResponse> orchestrateOnboardingEmployee(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody EmployeeCreationOrchestrationRequest request,
            CurrentUser user) {
        return ApiResponse.success(employeeOrchestration.execute(id, request, key, user));
    }

    @PostMapping("/onboarding/{id}/actions/{action}")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="executeOnboardingAction")
    public ApiResponse<OnboardingResponse> executeOnboardingAction(@PathVariable UUID id, @PathVariable OnboardingAction action, @RequestHeader("Idempotency-Key") String key, CurrentUser user) { return ApiResponse.success(workflows.onboardingAction(id,action,key,user)); }

    @GetMapping("/terminations")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="listTerminationCases")
    public ApiResponse<List<TerminationResponse>> listTerminationCases(CurrentUser user) { return ApiResponse.success(workflows.listTerminations(user)); }

    @PostMapping("/terminations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="createTerminationCase")
    public ApiResponse<TerminationResponse> createTerminationCase(@RequestHeader("Idempotency-Key") String key, @Valid @RequestBody TerminationRequest request, CurrentUser user) { return ApiResponse.success(workflows.createTermination(request,key,user)); }

    @GetMapping("/terminations/{id}")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="getTerminationCase")
    public ApiResponse<TerminationResponse> getTerminationCase(@PathVariable UUID id, CurrentUser user) { return ApiResponse.success(workflows.getTermination(id,user)); }

    @PostMapping("/terminations/{id}/approve")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="approveTerminationCase")
    public ApiResponse<TerminationResponse> approveTerminationCase(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) { return ApiResponse.success(workflows.approveTermination(id,key,user)); }

    @PostMapping("/terminations/{id}/execute")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId="executeTerminationCase")
    public ApiResponse<TerminationResponse> executeTerminationCase(@PathVariable UUID id, @RequestHeader("Idempotency-Key") String key, CurrentUser user) { return ApiResponse.success(workflows.executeTermination(id,key,user)); }
}
