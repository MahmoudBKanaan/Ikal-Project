package com.ikal.ops.hr.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record EmployeeCreationOrchestrationRequest(
    @NotNull @Valid CreateEmployeeRequest identity,
    @Valid EmployeeAssignmentRequest assignment,
    @Valid EmployeeAccountProvisioningRequest account,
    List<UUID> roleIds,
    List<UUID> accessScopeIds,
    List<@Valid CreateEmployeeDocumentRequest> documents) {}
