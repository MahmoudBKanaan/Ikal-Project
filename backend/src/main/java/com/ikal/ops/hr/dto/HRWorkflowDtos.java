package com.ikal.ops.hr.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.hr.domain.EmployeeAssignment;
import com.ikal.ops.hr.domain.EmployeeAssignmentStatus;
import com.ikal.ops.hr.domain.HRRequestMessage;
import com.ikal.ops.hr.domain.HRRequestHistory;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.domain.HRRequestType;
import com.ikal.ops.hr.domain.OnboardingCase;
import com.ikal.ops.hr.domain.OnboardingStatus;
import com.ikal.ops.hr.domain.TerminationCase;
import com.ikal.ops.hr.domain.TerminationAccessTiming;
import com.ikal.ops.hr.domain.TerminationRevocationStatus;
import com.ikal.ops.hr.domain.TerminationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class HRWorkflowDtos {
    private HRWorkflowDtos() {}

    public record AssignmentRequest(
            UUID legalEntityId,
            UUID brandId,
            UUID outletId,
            UUID departmentId,
            @NotBlank @Size(max = 255) String positionTitleEn,
            @NotBlank @Size(max = 255) String positionTitleAr,
            @NotNull LocalDate startDate,
            LocalDate endDate) {}

    public record AssignmentResponse(
            UUID id,
            UUID employeeId,
            UUID legalEntityId,
            UUID brandId,
            UUID outletId,
            UUID departmentId,
            String positionTitleEn,
            String positionTitleAr,
            LocalDate startDate,
            LocalDate endDate,
            EmployeeAssignmentStatus status) {
        public static AssignmentResponse from(EmployeeAssignment assignment) {
            return new AssignmentResponse(
                    assignment.getId(), assignment.getEmployeeId(),
                    assignment.getLegalEntityId(), assignment.getBrandId(),
                    assignment.getOutletId(), assignment.getDepartmentId(),
                    assignment.getPositionTitleEn(), assignment.getPositionTitleAr(),
                    assignment.getStartDate(), assignment.getEndDate(), assignment.getStatus());
        }
    }

    public record HRMessageRequest(@NotBlank @Size(max = 4000) String body) {}

    public record HRMessageResponse(
            UUID id, UUID requestId, UUID authorUserId, String body,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt) {
        public static HRMessageResponse from(HRRequestMessage message) {
            return new HRMessageResponse(
                    message.getId(), message.getHrRequestId(), message.getAuthorUserId(),
                    message.getBody(), message.getCreatedAt());
        }
    }

    public record HRRequestEmployeeContext(
            UUID id, String employeeNumber, String fullNameEn, String fullNameAr,
            UUID legalEntityId, UUID brandId) {}

    public record HRRequestRequesterContext(UUID userId, String displayName, String userType) {}

    public record HRRequestHistoryResponse(
            UUID id, HRRequestStatus fromStatus, HRRequestStatus toStatus, String eventType,
            UUID actorUserId, String reason,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant occurredAt) {
        public static HRRequestHistoryResponse from(HRRequestHistory value) {
            return new HRRequestHistoryResponse(value.getId(), value.getFromStatus(),
                    value.getToStatus(), value.getEventType(), value.getActorUserId(),
                    value.getReason(), value.getOccurredAt());
        }
    }

    public record HRRequestDetailResponse(
            HRRequestResponse request,
            HRRequestEmployeeContext employee,
            HRRequestRequesterContext requester,
            List<HRMessageResponse> messages,
            List<HRRequestHistoryResponse> history) {}

    public record HRRequestDecisionRequest(@NotBlank @Size(max = 2000) String reason) {}

    public record HRRequestSubmissionRequest(
            @NotNull HRRequestType type,
            @NotBlank @Size(max = 255) String title,
            @NotBlank @Size(max = 5000) String description) {}

    public record OnboardingRequest(
            UUID applicationId,
            UUID employeeId,
            @NotBlank @Size(max = 255) String nameEn,
            @NotBlank @Size(max = 255) String nameAr,
            @Size(max = 4000) String notes) {}

    public record OnboardingChecklistItem(String key, String owner, String status) {}

    public record OnboardingResponse(
            UUID id,
            UUID applicationId,
            UUID employeeId,
            UUID ownerUserId,
            String nameEn,
            String nameAr,
            String notes,
            OnboardingStatus status,
            boolean applicationAccepted,
            boolean documentsVerified,
            boolean accessProvisioned,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant activatedAt,
            List<String> allowedActions,
            List<OnboardingChecklistItem> checklist) {
        public static OnboardingResponse from(OnboardingCase onboarding) {
            return new OnboardingResponse(
                    onboarding.getId(), onboarding.getApplicationId(), onboarding.getEmployeeId(),
                    onboarding.getOwnerUserId(), onboarding.getNameEn(), onboarding.getNameAr(),
                    onboarding.getNotes(), onboarding.getStatus(),
                    onboarding.isApplicationAccepted(), onboarding.isDocumentsVerified(),
                    onboarding.isAccessProvisioned(), onboarding.getActivatedAt(),
                    allowedActions(onboarding), checklist(onboarding));
        }

        private static List<String> allowedActions(OnboardingCase value) {
            if (value.getStatus() == OnboardingStatus.ACTIVE
                    || value.getStatus() == OnboardingStatus.CANCELLED) return List.of();
            List<String> actions = new ArrayList<>();
            if (!value.isApplicationAccepted()) {
                actions.add("ACCEPT_APPLICATION");
            } else if (value.getStatus() == OnboardingStatus.DRAFT) {
                actions.add("START");
            } else {
                if (value.getEmployeeId() == null) actions.add("CREATE_EMPLOYEE");
                if (!value.isDocumentsVerified()) actions.add("VERIFY_DOCUMENTS");
                if (!value.isAccessProvisioned()) actions.add("PROVISION_ACCESS");
                if (value.getStatus() == OnboardingStatus.READY
                        && value.getEmployeeId() != null) actions.add("ACTIVATE");
            }
            actions.add("CANCEL");
            return List.copyOf(actions);
        }

        private static List<OnboardingChecklistItem> checklist(OnboardingCase value) {
            return List.of(
                    item("APPLICATION_ACCEPTANCE", "RECRUITMENT", value.isApplicationAccepted()),
                    item("EMPLOYEE_IDENTITY", "HR", value.getEmployeeId() != null),
                    item("DOCUMENTS", "HR_DOCUMENTS", value.isDocumentsVerified()),
                    item("ACCOUNT_AND_ACCESS", "SECURITY", value.isAccessProvisioned()),
                    item("ACTIVATION", "HR", value.getStatus() == OnboardingStatus.ACTIVE));
        }

        private static OnboardingChecklistItem item(String key, String owner, boolean complete) {
            return new OnboardingChecklistItem(key, owner, complete ? "COMPLETED" : "PENDING");
        }
    }

    public record TerminationRequest(
            @NotNull UUID employeeId,
            @NotBlank @Size(max = 1000) String reasonEn,
            @NotBlank @Size(max = 1000) String reasonAr,
            @NotNull @JsonFormat(shape = JsonFormat.Shape.STRING) Instant effectiveAt,
            @NotNull TerminationAccessTiming accessTiming,
            @NotNull TerminationChecklist checklist) {}

    public record TerminationChecklist(
            boolean assignmentsClosed,
            boolean documentsReviewed,
            boolean assetsReturned,
            boolean openRequestsResolved) {}

    public record TerminationResponse(
            UUID id,
            UUID employeeId,
            String reasonEn,
            String reasonAr,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant effectiveAt,
            TerminationAccessTiming accessTiming,
            TerminationChecklist checklist,
            BigDecimal finalCalculationAmount,
            String finalCalculationCurrency,
            TerminationRevocationStatus revocationStatus,
            int revokedSessions,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant revokedAt,
            TerminationStatus status,
            UUID requestedBy,
            UUID approvedBy,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant approvedAt,
            UUID executedBy,
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant executedAt) {
        public static TerminationResponse from(TerminationCase termination) {
            return new TerminationResponse(
                    termination.getId(), termination.getEmployeeId(), termination.getReasonEn(),
                    termination.getReasonAr(), termination.getEffectiveAt(), termination.getAccessTiming(),
                    new TerminationChecklist(termination.isAssignmentsClosed(),
                            termination.isDocumentsReviewed(), termination.isAssetsReturned(),
                            termination.isOpenRequestsResolved()),
                    termination.getFinalCalculationAmount(), termination.getFinalCalculationCurrency(),
                    termination.getRevocationStatus(), termination.getRevokedSessions(),
                    termination.getRevokedAt(), termination.getStatus(), termination.getCreatedBy(),
                    termination.getApprovedBy(), termination.getApprovedAt(),
                    termination.getExecutedBy(), termination.getExecutedAt());
        }
    }
}
