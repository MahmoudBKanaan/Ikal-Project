package com.ikal.ops.mgmt.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.mgmt.dto.ManagementDocumentResponse;
import com.ikal.ops.mgmt.dto.ManagementDocumentWriteRequest;
import com.ikal.ops.mgmt.service.ManagementDocumentService;
import com.ikal.ops.hr.service.EmployeeExactScopeAuthorizer;
import com.ikal.ops.payroll.dto.PayrollDtos.SalaryProfileResponse;
import com.ikal.ops.payroll.service.PayrollService;
import com.ikal.ops.recruitment.service.JobApplicationParentAuthorizer;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Temporary local-dev shims over {@code management_documents}. Not domain
 * implementations. ADR-051; contracts/reports/generic-completeness.json.
 */
@RestController
@RequestMapping("/api/v1")
public class IfmCompletenessController {
    private static final Map<String, String> ACTION_STATUS = Map.of();

    private final ManagementDocumentService documents;
    private final PayrollService payroll;
    private final EmployeeExactScopeAuthorizer employeeScope;
    private final JobApplicationParentAuthorizer applicationScope;

    public IfmCompletenessController(
            ManagementDocumentService documents,
            PayrollService payroll,
            EmployeeExactScopeAuthorizer employeeScope,
            JobApplicationParentAuthorizer applicationScope) {
        this.documents = Objects.requireNonNull(documents);
        this.payroll = Objects.requireNonNull(payroll);
        this.employeeScope = Objects.requireNonNull(employeeScope);
        this.applicationScope = Objects.requireNonNull(applicationScope);
    }


    @GetMapping("/recruitment/applications/{id}/notes")
    @PreAuthorize("hasAnyAuthority('recruitment.manage','recruitment.application.read')")
    public ApiResponse<List<ManagementDocumentResponse>> applicationNotes(
            CurrentUser user, @PathVariable UUID id) {
        applicationScope.require(id, user);
        return ApiResponse.success(documents.listByParent("APPLICATION_NOTE", id, user));
    }

    @PostMapping("/recruitment/applications/{id}/notes")
    @PreAuthorize("hasAnyAuthority('recruitment.manage')")
    public ApiResponse<ManagementDocumentResponse> createApplicationNote(
            CurrentUser user, @PathVariable UUID id, @Valid @RequestBody ManagementDocumentWriteRequest request) {
        applicationScope.require(id, user);
        return ApiResponse.success(documents.create("APPLICATION_NOTE", withParent(request, id), user));
    }

    @GetMapping("/hr/employees/{id}/salary-profiles")
    @PreAuthorize("hasAnyAuthority('payroll.salary_profile.read','payroll.manage','payroll.approve')")
    public ApiResponse<List<SalaryProfileResponse>> employeeSalaryProfiles(
            CurrentUser user, @PathVariable UUID id) {
        employeeScope.require(id, user,
                "payroll.salary_profile.read", "payroll.manage", "payroll.approve");
        return ApiResponse.success(payroll.salaryProfilesForEmployee(id, user));
    }

    private static ManagementDocumentWriteRequest withCustomer(
            ManagementDocumentWriteRequest request, UUID customerId) {
        return copy(request, customerId, request.employeeId(), request.parentId());
    }

    private static ManagementDocumentWriteRequest withParent(
            ManagementDocumentWriteRequest request, UUID parentId) {
        return copy(request, request.customerId(), request.employeeId(), parentId);
    }

    private static ManagementDocumentWriteRequest withEmployee(
            ManagementDocumentWriteRequest request, UUID employeeId) {
        return copy(request, request.customerId(), employeeId, request.parentId());
    }

    private static ManagementDocumentWriteRequest copy(
            ManagementDocumentWriteRequest request, UUID customerId, UUID employeeId, UUID parentId) {
        return new ManagementDocumentWriteRequest(
                request.legalEntityId(),
                request.brandId(),
                request.outletId(),
                request.kitchenId(),
                request.documentType(),
                request.code(),
                request.nameEn(),
                request.nameAr(),
                request.status(),
                customerId,
                employeeId,
                request.orderId(),
                parentId,
                request.quantity(),
                request.unitPrice(),
                request.amount(),
                request.taxAmount(),
                request.totalAmount(),
                request.currency(),
                request.rate(),
                request.notes(),
                request.attributes(),
                request.reason());
    }

    @SuppressWarnings("unused")
    private static Map<String, String> unused() {
        return ACTION_STATUS;
    }
}
