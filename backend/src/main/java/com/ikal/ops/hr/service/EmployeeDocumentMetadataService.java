package com.ikal.ops.hr.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeDocument;
import com.ikal.ops.hr.dto.CreateEmployeeDocumentRequest;
import com.ikal.ops.hr.dto.EmployeeDocumentResponse;
import com.ikal.ops.hr.repository.EmployeeDocumentRepository;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manages HR metadata links to already-uploaded, clean private employee files. */
@Service
public class EmployeeDocumentMetadataService {
    public static final String READ_PERMISSION = "hr.employee.sensitive.read";
    public static final String UPDATE_PERMISSION = "hr.employee.sensitive.update";
    private final EmployeeRepository employees;
    private final EmployeeDocumentRepository documents;
    private final FileAssetRepository files;
    private final PermissionService permissions;
    private final AuditService audit;

    public EmployeeDocumentMetadataService(EmployeeRepository employees,
            EmployeeDocumentRepository documents, FileAssetRepository files,
            PermissionService permissions, AuditService audit) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
        this.documents = Objects.requireNonNull(documents, "documents is required");
        this.files = Objects.requireNonNull(files, "files is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.audit = Objects.requireNonNull(audit, "audit is required");
    }

    @Transactional
    public EmployeeDocumentResponse create(UUID employeeId,
            CreateEmployeeDocumentRequest request, CurrentUser actor) {
        CreateEmployeeDocumentRequest command = Objects.requireNonNull(request, "request is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        Employee employee = employee(employeeId, user);
        RequiredScope scope = require(employee, user, UPDATE_PERMISSION);
        FileAsset file = files.findAccessibleByIdAndIkalCompanyId(
                        command.fileId(), user.ikalCompanyId())
                .filter(candidate -> candidate.getPurpose() == FilePurpose.EMPLOYEE_DOCUMENT)
                .filter(FileAsset::hasPassedVirusScan)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
        validateFileScope(file, employee);
        if (documents.existsByFileIdAndIkalCompanyIdAndDeletedAtIsNull(
                command.fileId(), user.ikalCompanyId())) {
            throw BusinessRuleException.duplicateCode();
        }
        EmployeeDocument saved = documents.save(new EmployeeDocument(user.ikalCompanyId(),
                employee.getId(), command.type(), command.fileId(), command.expiresAt()));
        audit.record(AuditCommand.of(user.ikalCompanyId(), employee.getLegalEntityId(),
                employee.getBrandId(), user.userId(), "hr.employee.document.metadata.created",
                "EMPLOYEE_DOCUMENT", saved.getId()));
        return response(saved);
    }

    @Transactional
    public List<EmployeeDocumentResponse> list(UUID employeeId, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        Employee employee = employee(employeeId, user);
        RequiredScope scope = require(employee, user, READ_PERMISSION);
        List<EmployeeDocumentResponse> result = documents
                .findAllByEmployeeIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        employee.getId(), user.ikalCompanyId())
                .stream().map(EmployeeDocumentMetadataService::response).toList();
        audit.recordEmployeeSensitiveDataRead(user.ikalCompanyId(), user.userId(),
                employee.getId(), scope);
        return result;
    }

    @Transactional
    public EmployeeDocumentResponse revoke(
            UUID employeeId, UUID documentId, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        Employee employee = employee(employeeId, user);
        require(employee, user, UPDATE_PERMISSION);
        EmployeeDocument document = documents
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        Objects.requireNonNull(documentId), user.ikalCompanyId())
                .filter(candidate -> candidate.getEmployeeId().equals(employee.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("employee_document"));
        document.revoke();
        EmployeeDocument saved = documents.save(document);
        audit.record(AuditCommand.of(
                user.ikalCompanyId(), employee.getLegalEntityId(), employee.getBrandId(),
                user.userId(), "hr.employee.document.revoked", "EMPLOYEE_DOCUMENT", saved.getId()));
        return response(saved);
    }

    private Employee employee(UUID id, CurrentUser user) {
        Objects.requireNonNull(id, "employeeId is required");
        return employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("employee"));
    }

    private RequiredScope require(Employee employee, CurrentUser user, String permission) {
        List<RequiredScope> candidates = new ArrayList<>(2);
        if (employee.getLegalEntityId() != null) candidates.add(RequiredScope.legalEntity(employee.getLegalEntityId()));
        if (employee.getBrandId() != null) candidates.add(RequiredScope.brand(employee.getBrandId()));
        RequiredScope granted = candidates.stream()
                .filter(scope -> permissions.hasPermission(user, permission, scope))
                .findFirst().orElse(null);
        if (granted != null) return granted;
        if (!candidates.isEmpty()) permissions.require(user, permission, candidates.getFirst());
        throw new AccessDeniedException("employee documents require legal-entity or brand scope");
    }

    private static void validateFileScope(FileAsset file, Employee employee) {
        if (file.getLegalEntityId() != null
                && !file.getLegalEntityId().equals(employee.getLegalEntityId())) {
            throw NotFoundOrAccessDeniedException.forResource("file");
        }
        if (file.getBrandId() != null && !file.getBrandId().equals(employee.getBrandId())) {
            throw NotFoundOrAccessDeniedException.forResource("file");
        }
    }

    private static EmployeeDocumentResponse response(EmployeeDocument document) {
        return new EmployeeDocumentResponse(document.getId(), document.getEmployeeId(),
                document.getType(), document.getFileId(), document.getStatus(),
                document.getExpiresAt());
    }
}
