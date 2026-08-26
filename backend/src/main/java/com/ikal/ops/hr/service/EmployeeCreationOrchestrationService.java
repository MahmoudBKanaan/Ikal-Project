package com.ikal.ops.hr.service;

import static com.ikal.ops.hr.dto.HRWorkflowDtos.AssignmentRequest;
import static com.ikal.ops.hr.dto.HRWorkflowDtos.AssignmentResponse;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeCreationOrchestrationStatus;
import com.ikal.ops.hr.domain.EmployeeCreationStep;
import com.ikal.ops.hr.domain.EmployeeCreationStepStatus;
import com.ikal.ops.hr.domain.HRCommandReceipt;
import com.ikal.ops.hr.dto.CreateEmployeeDocumentRequest;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.hr.dto.EmployeeAccountProvisioningRequest;
import com.ikal.ops.hr.dto.EmployeeAssignmentRequest;
import com.ikal.ops.hr.dto.EmployeeCreationOrchestrationRequest;
import com.ikal.ops.hr.dto.EmployeeCreationOrchestrationResponse;
import com.ikal.ops.hr.dto.EmployeeCreationStepResult;
import com.ikal.ops.hr.dto.EmployeeDocumentResponse;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.hr.repository.HRCommandReceiptRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CreateInternalUserRequest;
import com.ikal.ops.security.dto.InternalUserCreationResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.service.InternalUserCreationService;
import com.ikal.ops.security.service.UserAdminService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/**
 * Multi-step employee/account/access creation. Later-step failures leave the employee record and
 * return explicit recoverable state. Account identity provisioning is compensated by {@link
 * InternalUserCreationService}.
 */
@Service
public class EmployeeCreationOrchestrationService {
  public static final String MANAGE_PERMISSION = "hr.employee.manage";
  private static final String OPERATION = "employee-orchestration";

  private final EmployeeCreationService employees;
  private final EmployeeRepository employeeRepository;
  private final HRWorkflowService workflows;
  private final InternalUserCreationService accounts;
  private final UserAdminService users;
  private final EmployeeDocumentMetadataService documents;
  private final AppUserRepository appUsers;
  private final HRCommandReceiptRepository receipts;
  private final PermissionService permissions;
  private final AuditService audit;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  @org.springframework.beans.factory.annotation.Autowired
  public EmployeeCreationOrchestrationService(
      EmployeeCreationService employees,
      EmployeeRepository employeeRepository,
      HRWorkflowService workflows,
      InternalUserCreationService accounts,
      UserAdminService users,
      EmployeeDocumentMetadataService documents,
      AppUserRepository appUsers,
      HRCommandReceiptRepository receipts,
      PermissionService permissions,
      AuditService audit) {
    this(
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
        Clock.systemUTC());
  }

  EmployeeCreationOrchestrationService(
      EmployeeCreationService employees,
      EmployeeRepository employeeRepository,
      HRWorkflowService workflows,
      InternalUserCreationService accounts,
      UserAdminService users,
      EmployeeDocumentMetadataService documents,
      AppUserRepository appUsers,
      HRCommandReceiptRepository receipts,
      PermissionService permissions,
      AuditService audit,
      Clock clock) {
    this.employees = Objects.requireNonNull(employees);
    this.employeeRepository = Objects.requireNonNull(employeeRepository);
    this.workflows = Objects.requireNonNull(workflows);
    this.accounts = Objects.requireNonNull(accounts);
    this.users = Objects.requireNonNull(users);
    this.documents = Objects.requireNonNull(documents);
    this.appUsers = Objects.requireNonNull(appUsers);
    this.receipts = Objects.requireNonNull(receipts);
    this.permissions = Objects.requireNonNull(permissions);
    this.audit = Objects.requireNonNull(audit);
    this.clock = Objects.requireNonNull(clock);
  }

  public EmployeeCreationOrchestrationResponse create(
      EmployeeCreationOrchestrationRequest request, String idempotencyKey, CurrentUser actor) {
    CurrentUser user = requireActor(actor);
    EmployeeCreationOrchestrationRequest command = Objects.requireNonNull(request);
    String key = requireKey(idempotencyKey);
    String fingerprint = fingerprint(command);
    return receipts
        .findByCompanyIdAndKey(user.ikalCompanyId(), key)
        .map(receipt -> replayOrReject(receipt, fingerprint, command, key, user))
        .orElseGet(() -> execute(command, null, key, fingerprint, user));
  }

  public EmployeeCreationOrchestrationResponse resume(
      UUID employeeId,
      EmployeeCreationOrchestrationRequest request,
      String idempotencyKey,
      CurrentUser actor) {
    CurrentUser user = requireActor(actor);
    Employee employee =
        employeeRepository
            .findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                Objects.requireNonNull(employeeId), user.ikalCompanyId())
            .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("employee"));
    return execute(
        Objects.requireNonNull(request),
        toResponse(employee),
        requireKey(idempotencyKey),
        fingerprint(request) + "|resume:" + employeeId,
        user);
  }

  private EmployeeCreationOrchestrationResponse execute(
      EmployeeCreationOrchestrationRequest command,
      EmployeeResponse existing,
      String key,
      String fingerprint,
      CurrentUser actor) {
    List<EmployeeCreationStepResult> steps = new ArrayList<>();
    EmployeeResponse employee = existing;
    if (employee == null) {
      employee = createIdentity(command.identity(), steps, actor);
    } else {
      if (!matchesIdentity(employee, command.identity())) {
        throw BusinessRuleException.generic();
      }
      steps.add(completed(EmployeeCreationStep.IDENTITY, employee.id()));
    }
    if (employee == null) {
      return finish(
          EmployeeCreationOrchestrationStatus.FAILED,
          null,
          null,
          null,
          false,
          steps,
          key,
          fingerprint,
          actor);
    }
    UUID assignmentId = createAssignment(employee.id(), command.assignment(), key, steps, actor);
    UUID userId = provisionAccount(employee, command.account(), steps, actor);
    assignRoles(userId, command.roleIds(), steps, actor);
    assignScopes(userId, command.accessScopeIds(), steps, actor);
    registerDocuments(employee.id(), command.documents(), steps, actor);
    boolean failed =
        steps.stream()
            .anyMatch(
                step ->
                    step.status() == EmployeeCreationStepStatus.FAILED
                        || step.status() == EmployeeCreationStepStatus.COMPENSATED
                        || step.status() == EmployeeCreationStepStatus.BLOCKED);
    EmployeeCreationOrchestrationStatus status =
        failed
            ? EmployeeCreationOrchestrationStatus.PARTIAL
            : EmployeeCreationOrchestrationStatus.COMPLETED;
    return finish(
        status, employee.id(), userId, assignmentId, failed, steps, key, fingerprint, actor);
  }

  private EmployeeResponse createIdentity(
      CreateEmployeeRequest identity, List<EmployeeCreationStepResult> steps, CurrentUser actor) {
    try {
      EmployeeResponse created = employees.create(identity, actor);
      steps.add(completed(EmployeeCreationStep.IDENTITY, created.id()));
      return created;
    } catch (RuntimeException exception) {
      steps.add(failed(EmployeeCreationStep.IDENTITY, errorCode(exception)));
      return null;
    }
  }

  private UUID createAssignment(
      UUID employeeId,
      EmployeeAssignmentRequest assignment,
      String parentKey,
      List<EmployeeCreationStepResult> steps,
      CurrentUser actor) {
    if (assignment == null) {
      steps.add(skipped(EmployeeCreationStep.ASSIGNMENT));
      return null;
    }
    List<AssignmentResponse> existing = workflows.listAssignments(employeeId, actor);
    if (!existing.isEmpty()) {
      AssignmentResponse matching =
          existing.stream()
              .filter(candidate -> matchesAssignment(candidate, assignment))
              .findFirst()
              .orElse(null);
      if (matching == null) {
        steps.add(failed(EmployeeCreationStep.ASSIGNMENT, "assignment-conflict"));
        return null;
      }
      steps.add(completed(EmployeeCreationStep.ASSIGNMENT, matching.id()));
      return matching.id();
    }
    try {
      AssignmentResponse created =
          workflows.createAssignment(
              employeeId, toWorkflowAssignment(assignment), childKey(parentKey, "asg"), actor);
      steps.add(completed(EmployeeCreationStep.ASSIGNMENT, created.id()));
      return created.id();
    } catch (RuntimeException exception) {
      steps.add(failed(EmployeeCreationStep.ASSIGNMENT, errorCode(exception)));
      return null;
    }
  }

  private UUID provisionAccount(
      EmployeeResponse employee,
      EmployeeAccountProvisioningRequest account,
      List<EmployeeCreationStepResult> steps,
      CurrentUser actor) {
    if (account == null) {
      steps.add(skipped(EmployeeCreationStep.ACCOUNT));
      return null;
    }
    String email = account.email().trim().toLowerCase();
    AppUser existing =
        appUsers
            .findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(actor.ikalCompanyId(), email)
            .orElse(null);
    if (existing != null) {
      steps.add(completed(EmployeeCreationStep.ACCOUNT, existing.getId()));
      return existing.getId();
    }
    if (!actor.hasPermission("security.user.manage")) {
      steps.add(failed(EmployeeCreationStep.ACCOUNT, "permission-denied"));
      return null;
    }
    try {
      InternalUserCreationResponse created =
          accounts.createEmployee(
              new CreateInternalUserRequest(
                  email,
                  employee.fullNameEn(),
                  employee.phone(),
                  UserType.EMPLOYEE,
                  temporaryPassword()));
      steps.add(completed(EmployeeCreationStep.ACCOUNT, created.userId()));
      return created.userId();
    } catch (RuntimeException exception) {
      steps.add(
          new EmployeeCreationStepResult(
              EmployeeCreationStep.ACCOUNT,
              EmployeeCreationStepStatus.COMPENSATED,
              null,
              errorCode(exception)));
      return null;
    }
  }

  private void assignRoles(
      UUID userId, List<UUID> roleIds, List<EmployeeCreationStepResult> steps, CurrentUser actor) {
    if (roleIds == null || roleIds.isEmpty()) {
      steps.add(skipped(EmployeeCreationStep.ROLES));
      return;
    }
    if (userId == null) {
      steps.add(blocked(EmployeeCreationStep.ROLES, "account-missing"));
      return;
    }
    if (!actor.hasPermission("security.user.manage")) {
      steps.add(failed(EmployeeCreationStep.ROLES, "permission-denied"));
      return;
    }
    try {
      users.assignRoles(userId, roleIds);
      steps.add(completed(EmployeeCreationStep.ROLES, userId));
    } catch (RuntimeException exception) {
      steps.add(failed(EmployeeCreationStep.ROLES, errorCode(exception)));
    }
  }

  private void assignScopes(
      UUID userId,
      List<UUID> accessScopeIds,
      List<EmployeeCreationStepResult> steps,
      CurrentUser actor) {
    if (accessScopeIds == null || accessScopeIds.isEmpty()) {
      steps.add(skipped(EmployeeCreationStep.SCOPES));
      return;
    }
    if (userId == null) {
      steps.add(blocked(EmployeeCreationStep.SCOPES, "account-missing"));
      return;
    }
    if (!actor.hasPermission("security.scope.manage")) {
      steps.add(failed(EmployeeCreationStep.SCOPES, "permission-denied"));
      return;
    }
    try {
      users.assignScopes(userId, accessScopeIds);
      steps.add(completed(EmployeeCreationStep.SCOPES, userId));
    } catch (RuntimeException exception) {
      steps.add(failed(EmployeeCreationStep.SCOPES, errorCode(exception)));
    }
  }

  private void registerDocuments(
      UUID employeeId,
      List<CreateEmployeeDocumentRequest> documents,
      List<EmployeeCreationStepResult> steps,
      CurrentUser actor) {
    if (documents == null || documents.isEmpty()) {
      steps.add(skipped(EmployeeCreationStep.DOCUMENTS));
      return;
    }
    if (!actor.hasPermission("hr.employee.sensitive.update")) {
      steps.add(failed(EmployeeCreationStep.DOCUMENTS, "permission-denied"));
      return;
    }
    UUID lastId = null;
    try {
      List<EmployeeDocumentResponse> existing = this.documents.list(employeeId, actor);
      for (CreateEmployeeDocumentRequest document : documents) {
        EmployeeDocumentResponse saved =
            existing.stream()
                .filter(candidate -> candidate.fileId().equals(document.fileId()))
                .findFirst()
                .orElseGet(() -> this.documents.create(employeeId, document, actor));
        lastId = saved.id();
      }
      steps.add(completed(EmployeeCreationStep.DOCUMENTS, lastId));
    } catch (RuntimeException exception) {
      steps.add(failed(EmployeeCreationStep.DOCUMENTS, errorCode(exception)));
    }
  }

  private EmployeeCreationOrchestrationResponse finish(
      EmployeeCreationOrchestrationStatus status,
      UUID employeeId,
      UUID userId,
      UUID assignmentId,
      boolean recoverable,
      List<EmployeeCreationStepResult> steps,
      String key,
      String fingerprint,
      CurrentUser actor) {
    if (employeeId != null
        && receipts.findByCompanyIdAndKey(actor.ikalCompanyId(), key).isEmpty()) {
      receipts.save(
          new HRCommandReceipt(
              actor.ikalCompanyId(), key, OPERATION, fingerprint, employeeId, Instant.now(clock)));
    }
    if (employeeId != null) {
      audit.record(
          AuditCommand.of(
              actor.ikalCompanyId(),
              null,
              actor.userId(),
              "hr.employee.orchestration." + status.name().toLowerCase(),
              "EMPLOYEE",
              employeeId));
    }
    return new EmployeeCreationOrchestrationResponse(
        status, employeeId, userId, assignmentId, recoverable, List.copyOf(steps));
  }

  private EmployeeCreationOrchestrationResponse replayOrReject(
      HRCommandReceipt receipt,
      String fingerprint,
      EmployeeCreationOrchestrationRequest command,
      String key,
      CurrentUser actor) {
    if (!OPERATION.equals(receipt.getOperation())
        || !fingerprint.equals(receipt.getFingerprint())) {
      throw BusinessRuleException.generic();
    }
    Employee employee =
        employeeRepository
            .findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                receipt.getResourceId(), actor.ikalCompanyId())
            .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("employee"));
    return execute(command, toResponse(employee), key, fingerprint, actor);
  }

  private CurrentUser requireActor(CurrentUser actor) {
    CurrentUser user = Objects.requireNonNull(actor, "actor is required");
    permissions.require(user, MANAGE_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
    return user;
  }

  private String temporaryPassword() {
    byte[] bytes = new byte[24];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private static EmployeeResponse toResponse(Employee employee) {
    return new EmployeeResponse(
        employee.getId(),
        employee.getLegalEntityId(),
        employee.getBrandId(),
        employee.getEmployeeNumber(),
        employee.getFullNameEn(),
        employee.getFullNameAr(),
        employee.getPhone(),
        employee.getEmail(),
        employee.getHireDate(),
        employee.getStatus());
  }

  private static AssignmentRequest toWorkflowAssignment(EmployeeAssignmentRequest request) {
    return new AssignmentRequest(
        request.legalEntityId(),
        request.brandId(),
        request.outletId(),
        request.departmentId(),
        request.positionTitleEn(),
        request.positionTitleAr(),
        request.startDate(),
        request.endDate());
  }

  private static boolean matchesIdentity(EmployeeResponse employee, CreateEmployeeRequest request) {
    return Objects.equals(employee.legalEntityId(), request.legalEntityId())
        && Objects.equals(employee.brandId(), request.brandId())
        && Objects.equals(employee.employeeNumber(), request.employeeNumber())
        && Objects.equals(employee.fullNameEn(), request.fullNameEn())
        && Objects.equals(employee.fullNameAr(), request.fullNameAr())
        && Objects.equals(employee.phone(), request.phone())
        && Objects.equals(employee.email(), request.email())
        && Objects.equals(employee.hireDate(), request.hireDate());
  }

  private static boolean matchesAssignment(
      AssignmentResponse existing, EmployeeAssignmentRequest request) {
    return Objects.equals(existing.legalEntityId(), request.legalEntityId())
        && Objects.equals(existing.brandId(), request.brandId())
        && Objects.equals(existing.outletId(), request.outletId())
        && Objects.equals(existing.departmentId(), request.departmentId())
        && Objects.equals(existing.positionTitleEn(), request.positionTitleEn())
        && Objects.equals(existing.positionTitleAr(), request.positionTitleAr())
        && Objects.equals(existing.startDate(), request.startDate())
        && Objects.equals(existing.endDate(), request.endDate());
  }

  private static EmployeeCreationStepResult completed(EmployeeCreationStep id, UUID resourceId) {
    return new EmployeeCreationStepResult(
        id, EmployeeCreationStepStatus.COMPLETED, resourceId, null);
  }

  private static EmployeeCreationStepResult skipped(EmployeeCreationStep id) {
    return new EmployeeCreationStepResult(id, EmployeeCreationStepStatus.SKIPPED, null, null);
  }

  private static EmployeeCreationStepResult failed(EmployeeCreationStep id, String errorCode) {
    return new EmployeeCreationStepResult(id, EmployeeCreationStepStatus.FAILED, null, errorCode);
  }

  private static EmployeeCreationStepResult blocked(EmployeeCreationStep id, String errorCode) {
    return new EmployeeCreationStepResult(id, EmployeeCreationStepStatus.BLOCKED, null, errorCode);
  }

  private static String errorCode(RuntimeException exception) {
    if (exception instanceof AccessDeniedException) {
      return "permission-denied";
    }
    if (exception instanceof BusinessRuleException) {
      return "business-rule";
    }
    if (exception instanceof NotFoundOrAccessDeniedException) {
      return "not-found-or-concealed";
    }
    if (exception instanceof IllegalArgumentException) {
      return "validation";
    }
    return "integration-error";
  }

  private static String requireKey(String key) {
    if (key == null || !key.trim().matches("[A-Za-z0-9._:-]{8,128}")) {
      throw new IllegalArgumentException(
          "Idempotency-Key is required and must be 8-128 safe characters");
    }
    return key.trim();
  }

  private static String childKey(String parent, String suffix) {
    String value = parent + "-" + suffix;
    return value.length() <= 128 ? value : value.substring(0, 128);
  }

  private static String fingerprint(EmployeeCreationOrchestrationRequest request) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(Objects.toString(request, "").getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException(exception);
    }
  }
}
