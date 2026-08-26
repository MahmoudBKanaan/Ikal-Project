package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.hr.domain.DocumentStatus;
import com.ikal.ops.hr.domain.DocumentType;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeCreationOrchestrationStatus;
import com.ikal.ops.hr.domain.EmployeeCreationStep;
import com.ikal.ops.hr.domain.EmployeeCreationStepStatus;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.CreateEmployeeDocumentRequest;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.hr.dto.EmployeeAccountProvisioningRequest;
import com.ikal.ops.hr.dto.EmployeeAssignmentRequest;
import com.ikal.ops.hr.dto.EmployeeCreationOrchestrationRequest;
import com.ikal.ops.hr.dto.EmployeeDocumentResponse;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.dto.HRWorkflowDtos.AssignmentResponse;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.hr.repository.HRCommandReceiptRepository;
import com.ikal.ops.hr.domain.HRCommandReceipt;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.dto.InternalUserCreationResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.service.InternalUserCreationService;
import com.ikal.ops.security.service.UserAdminService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmployeeCreationOrchestrationServiceTest {
  @Mock private EmployeeCreationService employees;
  @Mock private EmployeeRepository employeeRepository;
  @Mock private HRWorkflowService workflows;
  @Mock private InternalUserCreationService accounts;
  @Mock private UserAdminService users;
  @Mock private EmployeeDocumentMetadataService documents;
  @Mock private AppUserRepository appUsers;
  @Mock private HRCommandReceiptRepository receipts;
  @Mock private PermissionService permissions;
  @Mock private AuditService audit;

  private EmployeeCreationOrchestrationService service;
  private CurrentUser actor;
  private EmployeeCreationOrchestrationRequest request;
  private UUID employeeId;
  private UUID userId;
  private UUID assignmentId;
  private UUID documentId;

  @BeforeEach
  void setUp() {
    UUID companyId = UUID.randomUUID();
    actor =
        new CurrentUser(
            UUID.randomUUID(),
            companyId,
            "hr-manager",
            Set.of(
                "hr.employee.manage",
                "hr.employee.sensitive.update",
                "security.user.manage",
                "security.scope.manage"),
            Set.of());
    employeeId = UUID.randomUUID();
    userId = UUID.randomUUID();
    assignmentId = UUID.randomUUID();
    documentId = UUID.randomUUID();
    UUID legalEntityId = UUID.randomUUID();
    UUID brandId = UUID.randomUUID();
    UUID outletId = UUID.randomUUID();
    UUID departmentId = UUID.randomUUID();
    UUID roleId = UUID.randomUUID();
    UUID scopeId = UUID.randomUUID();
    UUID fileId = UUID.randomUUID();
    CreateEmployeeRequest identity =
        new CreateEmployeeRequest(
            legalEntityId,
            brandId,
            "EMP-032",
            "Test Employee",
            "موظف اختبار",
            "+966500000032",
            "employee32@example.invalid",
            LocalDate.of(2026, 8, 23));
    EmployeeAssignmentRequest assignment =
        new EmployeeAssignmentRequest(
            legalEntityId,
            brandId,
            outletId,
            departmentId,
            "Operations Specialist",
            "أخصائي عمليات",
            LocalDate.of(2026, 8, 23),
            null);
    request =
        new EmployeeCreationOrchestrationRequest(
            identity,
            assignment,
            new EmployeeAccountProvisioningRequest("employee32@example.invalid"),
            List.of(roleId),
            List.of(scopeId),
            List.of(
                new CreateEmployeeDocumentRequest(DocumentType.EMPLOYMENT_CONTRACT, fileId, null)));
    service =
        new EmployeeCreationOrchestrationService(
            employees,
            employeeRepository,
            workflows,
            accounts,
            users,
            documents,
            appUsers,
            receipts,
            permissions,
            audit,
            Clock.fixed(Instant.parse("2026-08-23T12:00:00Z"), ZoneOffset.UTC));
    lenient().when(receipts.findByCompanyIdAndKey(any(), any())).thenReturn(Optional.empty());
    lenient().when(employees.create(eq(identity), eq(actor)))
        .thenReturn(
            new EmployeeResponse(
                employeeId,
                legalEntityId,
                brandId,
                "EMP-032",
                "Test Employee",
                "موظف اختبار",
                "+966500000032",
                "employee32@example.invalid",
                LocalDate.of(2026, 8, 23),
                EmployeeStatus.ACTIVE));
    lenient().when(workflows.listAssignments(employeeId, actor)).thenReturn(List.of());
    lenient().when(workflows.createAssignment(eq(employeeId), any(), any(), eq(actor)))
        .thenReturn(
            new AssignmentResponse(
                assignmentId,
                employeeId,
                legalEntityId,
                brandId,
                outletId,
                departmentId,
                "Operations Specialist",
                "أخصائي عمليات",
                LocalDate.of(2026, 8, 23),
                null,
                com.ikal.ops.hr.domain.EmployeeAssignmentStatus.ACTIVE));
    lenient().when(appUsers.findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(any(), any()))
        .thenReturn(Optional.empty());
  }

  @Test
  void completesIdentityAssignmentAccountAccessAndDocuments() {
    when(accounts.createEmployee(any()))
        .thenReturn(
            new InternalUserCreationResponse(
                userId,
                actor.ikalCompanyId(),
                "employee32@example.invalid",
                UserType.EMPLOYEE,
                true,
                true));
    when(documents.create(eq(employeeId), any(), eq(actor)))
        .thenReturn(
            new EmployeeDocumentResponse(
                documentId,
                employeeId,
                DocumentType.EMPLOYMENT_CONTRACT,
                request.documents().getFirst().fileId(),
                DocumentStatus.ACTIVE,
                null));

    var result = service.create(request, "ifm32-success-001", actor);

    assertThat(result.status()).isEqualTo(EmployeeCreationOrchestrationStatus.COMPLETED);
    assertThat(result.recoverable()).isFalse();
    assertThat(result.employeeId()).isEqualTo(employeeId);
    assertThat(result.userId()).isEqualTo(userId);
    assertThat(result.assignmentId()).isEqualTo(assignmentId);
    assertThat(result.steps())
        .allMatch(step -> step.status() == EmployeeCreationStepStatus.COMPLETED);
    verify(users).assignRoles(userId, request.roleIds());
    verify(users).assignScopes(userId, request.accessScopeIds());
    verify(receipts).save(any());
  }

  @Test
  void exposesRecoverablePartialStateWhenAccountProvisioningIsCompensated() {
    when(accounts.createEmployee(any())).thenThrow(new IllegalStateException("provider failed"));
    when(documents.create(eq(employeeId), any(), eq(actor)))
        .thenReturn(
            new EmployeeDocumentResponse(
                documentId,
                employeeId,
                DocumentType.EMPLOYMENT_CONTRACT,
                request.documents().getFirst().fileId(),
                DocumentStatus.ACTIVE,
                null));

    var result = service.create(request, "ifm32-partial-001", actor);

    assertThat(result.status()).isEqualTo(EmployeeCreationOrchestrationStatus.PARTIAL);
    assertThat(result.recoverable()).isTrue();
    assertThat(result.employeeId()).isEqualTo(employeeId);
    assertThat(result.steps())
        .anySatisfy(
            step -> {
              assertThat(step.id()).isEqualTo(EmployeeCreationStep.ACCOUNT);
              assertThat(step.status()).isEqualTo(EmployeeCreationStepStatus.COMPENSATED);
              assertThat(step.errorCode()).isEqualTo("integration-error");
            })
        .anySatisfy(
            step -> {
              assertThat(step.id()).isEqualTo(EmployeeCreationStep.ROLES);
              assertThat(step.status()).isEqualTo(EmployeeCreationStepStatus.BLOCKED);
              assertThat(step.errorCode()).isEqualTo("account-missing");
            })
        .anySatisfy(
            step -> {
              assertThat(step.id()).isEqualTo(EmployeeCreationStep.SCOPES);
              assertThat(step.status()).isEqualTo(EmployeeCreationStepStatus.BLOCKED);
            });
  }

  @Test
  void identityFailureStopsBeforeCreatingAnyDependentResource() {
    when(employees.create(any(), eq(actor))).thenThrow(new IllegalArgumentException("invalid"));

    var result = service.create(request, "ifm34-identity-failure", actor);

    assertThat(result.status()).isEqualTo(EmployeeCreationOrchestrationStatus.FAILED);
    assertThat(result.steps()).containsExactly(
        new com.ikal.ops.hr.dto.EmployeeCreationStepResult(
            EmployeeCreationStep.IDENTITY, EmployeeCreationStepStatus.FAILED, null, "validation"));
    verify(workflows, never()).createAssignment(any(), any(), any(), any());
    verify(accounts, never()).createEmployee(any());
    verify(documents, never()).create(any(), any(), any());
  }

  @Test
  void assignmentFailureIsRecoverableAndDoesNotDuplicateTheEmployee() {
    when(workflows.createAssignment(eq(employeeId), any(), any(), eq(actor)))
        .thenThrow(new IllegalStateException("assignment unavailable"));
    when(accounts.createEmployee(any())).thenReturn(new InternalUserCreationResponse(
        userId, actor.ikalCompanyId(), "employee32@example.invalid", UserType.EMPLOYEE, true, true));
    when(documents.create(eq(employeeId), any(), eq(actor))).thenReturn(document());

    var result = service.create(request, "ifm34-assignment-failure", actor);

    assertStep(result, EmployeeCreationStep.ASSIGNMENT, EmployeeCreationStepStatus.FAILED);
    assertThat(result.status()).isEqualTo(EmployeeCreationOrchestrationStatus.PARTIAL);
    verify(employees).create(request.identity(), actor);
  }

  @Test
  void roleFailureIsReportedWithoutRollingBackTheAccount() {
    when(accounts.createEmployee(any())).thenReturn(new InternalUserCreationResponse(
        userId, actor.ikalCompanyId(), "employee32@example.invalid", UserType.EMPLOYEE, true, true));
    doThrow(new IllegalStateException("role store unavailable"))
        .when(users).assignRoles(userId, request.roleIds());
    when(documents.create(eq(employeeId), any(), eq(actor))).thenReturn(document());

    var result = service.create(request, "ifm34-role-failure", actor);

    assertStep(result, EmployeeCreationStep.ROLES, EmployeeCreationStepStatus.FAILED);
    assertThat(result.employeeId()).isEqualTo(employeeId);
    assertThat(result.userId()).isEqualTo(userId);
  }

  @Test
  void scopeFailureIsReportedWithoutRepeatingPriorSteps() {
    when(accounts.createEmployee(any())).thenReturn(new InternalUserCreationResponse(
        userId, actor.ikalCompanyId(), "employee32@example.invalid", UserType.EMPLOYEE, true, true));
    doThrow(new IllegalStateException("scope store unavailable"))
        .when(users).assignScopes(userId, request.accessScopeIds());
    when(documents.create(eq(employeeId), any(), eq(actor))).thenReturn(document());

    var result = service.create(request, "ifm34-scope-failure", actor);

    assertStep(result, EmployeeCreationStep.SCOPES, EmployeeCreationStepStatus.FAILED);
    assertThat(result.recoverable()).isTrue();
  }

  @Test
  void documentFailureIsRecoverableAndExistingFileIsReusedOnRetry() {
    when(accounts.createEmployee(any())).thenReturn(new InternalUserCreationResponse(
        userId, actor.ikalCompanyId(), "employee32@example.invalid", UserType.EMPLOYEE, true, true));
    when(documents.create(eq(employeeId), any(), eq(actor)))
        .thenThrow(new IllegalStateException("document store unavailable"));

    var failed = service.create(request, "ifm34-document-failure", actor);

    assertStep(failed, EmployeeCreationStep.DOCUMENTS, EmployeeCreationStepStatus.FAILED);

    org.mockito.Mockito.reset(documents);
    when(documents.list(employeeId, actor)).thenReturn(List.of(document()));
    Employee existing = org.mockito.Mockito.mock(Employee.class);
    when(existing.getId()).thenReturn(employeeId);
    when(existing.getLegalEntityId()).thenReturn(request.identity().legalEntityId());
    when(existing.getBrandId()).thenReturn(request.identity().brandId());
    when(existing.getEmployeeNumber()).thenReturn(request.identity().employeeNumber());
    when(existing.getFullNameEn()).thenReturn(request.identity().fullNameEn());
    when(existing.getFullNameAr()).thenReturn(request.identity().fullNameAr());
    when(existing.getPhone()).thenReturn(request.identity().phone());
    when(existing.getEmail()).thenReturn(request.identity().email());
    when(existing.getHireDate()).thenReturn(request.identity().hireDate());
    when(existing.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
    when(employeeRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
        employeeId, actor.ikalCompanyId())).thenReturn(Optional.of(existing));
    AssignmentResponse priorAssignment = new AssignmentResponse(
        assignmentId, employeeId, request.identity().legalEntityId(), request.identity().brandId(),
        null, null, "Operations Specialist", "أخصائي عمليات",
        request.identity().hireDate(), null,
        com.ikal.ops.hr.domain.EmployeeAssignmentStatus.ACTIVE);
    when(workflows.listAssignments(employeeId, actor)).thenReturn(List.of(priorAssignment));
    AppUser existingAccount = org.mockito.Mockito.mock(AppUser.class);
    when(existingAccount.getId()).thenReturn(userId);
    when(appUsers.findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(
        actor.ikalCompanyId(), "employee32@example.invalid"))
        .thenReturn(Optional.of(existingAccount));
    var recovered = service.resume(employeeId, request, "ifm34-document-retry", actor);

    assertStep(recovered, EmployeeCreationStep.DOCUMENTS, EmployeeCreationStepStatus.COMPLETED);
    verify(documents, never()).create(any(), any(), any());
    verify(employees).create(request.identity(), actor);
    verify(accounts).createEmployee(any());
    verify(workflows).createAssignment(eq(employeeId), any(), any(), eq(actor));
  }

  @Test
  void sameKeyRetryResumesTheReceiptWithoutDuplicateEmployeeAccountAssignmentOrDocument() {
    when(accounts.createEmployee(any())).thenReturn(new InternalUserCreationResponse(
        userId, actor.ikalCompanyId(), "employee32@example.invalid", UserType.EMPLOYEE, true, true));
    when(documents.create(eq(employeeId), any(), eq(actor)))
        .thenThrow(new IllegalStateException("temporary document failure"));

    var first = service.create(request, "ifm34-same-key-retry", actor);
    assertStep(first, EmployeeCreationStep.DOCUMENTS, EmployeeCreationStepStatus.FAILED);
    ArgumentCaptor<HRCommandReceipt> receiptCaptor = ArgumentCaptor.forClass(HRCommandReceipt.class);
    verify(receipts).save(receiptCaptor.capture());

    Employee existing = existingEmployee();
    when(receipts.findByCompanyIdAndKey(actor.ikalCompanyId(), "ifm34-same-key-retry"))
        .thenReturn(Optional.of(receiptCaptor.getValue()));
    when(employeeRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
        employeeId, actor.ikalCompanyId())).thenReturn(Optional.of(existing));
    when(workflows.listAssignments(employeeId, actor)).thenReturn(List.of(existingAssignment()));
    AppUser existingAccount = org.mockito.Mockito.mock(AppUser.class);
    when(existingAccount.getId()).thenReturn(userId);
    when(appUsers.findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(
        actor.ikalCompanyId(), "employee32@example.invalid"))
        .thenReturn(Optional.of(existingAccount));
    org.mockito.Mockito.reset(documents);
    when(documents.list(employeeId, actor)).thenReturn(List.of(document()));

    var retry = service.create(request, "ifm34-same-key-retry", actor);

    assertThat(retry.status())
        .as(retry.steps().toString())
        .isEqualTo(EmployeeCreationOrchestrationStatus.COMPLETED);
    verify(employees, times(1)).create(request.identity(), actor);
    verify(accounts, times(1)).createEmployee(any());
    verify(workflows, times(1)).createAssignment(eq(employeeId), any(), any(), eq(actor));
    verify(documents, never()).create(any(), any(), any());
  }

  private Employee existingEmployee() {
    Employee existing = org.mockito.Mockito.mock(Employee.class);
    when(existing.getId()).thenReturn(employeeId);
    when(existing.getLegalEntityId()).thenReturn(request.identity().legalEntityId());
    when(existing.getBrandId()).thenReturn(request.identity().brandId());
    when(existing.getEmployeeNumber()).thenReturn(request.identity().employeeNumber());
    when(existing.getFullNameEn()).thenReturn(request.identity().fullNameEn());
    when(existing.getFullNameAr()).thenReturn(request.identity().fullNameAr());
    when(existing.getPhone()).thenReturn(request.identity().phone());
    when(existing.getEmail()).thenReturn(request.identity().email());
    when(existing.getHireDate()).thenReturn(request.identity().hireDate());
    when(existing.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
    return existing;
  }

  private AssignmentResponse existingAssignment() {
    EmployeeAssignmentRequest assignment = request.assignment();
    return new AssignmentResponse(
        assignmentId, employeeId, assignment.legalEntityId(), assignment.brandId(),
        assignment.outletId(), assignment.departmentId(),
        assignment.positionTitleEn(), assignment.positionTitleAr(),
        assignment.startDate(), assignment.endDate(),
        com.ikal.ops.hr.domain.EmployeeAssignmentStatus.ACTIVE);
  }

  private EmployeeDocumentResponse document() {
    return new EmployeeDocumentResponse(
        documentId, employeeId, DocumentType.EMPLOYMENT_CONTRACT,
        request.documents().getFirst().fileId(), DocumentStatus.ACTIVE, null);
  }

  private static void assertStep(
      com.ikal.ops.hr.dto.EmployeeCreationOrchestrationResponse result,
      EmployeeCreationStep id,
      EmployeeCreationStepStatus status) {
    assertThat(result.steps()).anySatisfy(step -> {
      assertThat(step.id()).isEqualTo(id);
      assertThat(step.status()).isEqualTo(status);
    });
  }
}
