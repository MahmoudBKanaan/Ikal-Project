package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.dto.CreateEmployeeDocumentRequest;
import com.ikal.ops.hr.dto.EmployeeDocumentResponse;
import com.ikal.ops.hr.service.EmployeeDocumentMetadataService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hr/employees/{employeeId}/documents")
public class EmployeeDocumentController {
    private final EmployeeDocumentMetadataService documents;

    public EmployeeDocumentController(EmployeeDocumentMetadataService documents) {
        this.documents = Objects.requireNonNull(documents);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('hr.employee.sensitive.read')")
    @Operation(operationId = "listEmployeeDocuments")
    public ApiResponse<List<EmployeeDocumentResponse>> listEmployeeDocuments(
            @PathVariable UUID employeeId, CurrentUser currentUser) {
        return ApiResponse.success(documents.list(employeeId, currentUser));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('hr.employee.sensitive.update')")
    @Operation(operationId = "createEmployeeDocument")
    public ApiResponse<EmployeeDocumentResponse> createEmployeeDocument(
            @PathVariable UUID employeeId,
            @Valid @RequestBody CreateEmployeeDocumentRequest request,
            CurrentUser currentUser) {
        return ApiResponse.success(documents.create(employeeId, request, currentUser));
    }

}
