package com.ikal.ops.hr.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "onboarding_cases")
public class OnboardingCase extends IkalScopedEntity {
    @Column(name = "application_id", updatable = false)
    private UUID applicationId;

    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(name = "owner_user_id")
    private UUID ownerUserId;

    @Column(name = "application_accepted", nullable = false)
    private boolean applicationAccepted;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Column(name = "notes", length = 4000)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private OnboardingStatus status;

    @Column(name = "documents_verified", nullable = false)
    private boolean documentsVerified;

    @Column(name = "access_provisioned", nullable = false)
    private boolean accessProvisioned;

    @Column(name = "activated_at")
    private Instant activatedAt;

    protected OnboardingCase() {}

    public OnboardingCase(
            UUID companyId,
            UUID applicationId,
            UUID employeeId,
            String nameEn,
            String nameAr,
            String notes) {
        super(companyId);
        this.applicationId = applicationId;
        this.employeeId = employeeId;
        this.applicationAccepted = applicationId == null;
        this.nameEn = text(nameEn, "nameEn", 255);
        this.nameAr = text(nameAr, "nameAr", 255);
        this.notes = optional(notes, 4000);
        this.status = OnboardingStatus.DRAFT;
    }

    public void assignOwner(UUID ownerUserId) {
        this.ownerUserId = Objects.requireNonNull(ownerUserId, "ownerUserId is required");
    }

    public void acceptApplication() {
        if (applicationId == null || applicationAccepted || status != OnboardingStatus.DRAFT) {
            throw new IllegalStateException("application acceptance is not allowed");
        }
        applicationAccepted = true;
    }

    public void attachEmployee(UUID employeeId) {
        UUID value = Objects.requireNonNull(employeeId, "employeeId is required");
        if (this.employeeId != null && !this.employeeId.equals(value)) {
            throw new IllegalStateException("onboarding employee is immutable");
        }
        this.employeeId = value;
    }

    public void synchronizeOrchestration(boolean documentsComplete, boolean accessComplete) {
        if (documentsComplete) documentsVerified = true;
        if (accessComplete) accessProvisioned = true;
        ready();
    }

    public void action(OnboardingAction action, Instant now) {
        Objects.requireNonNull(action, "action is required");
        if (status == OnboardingStatus.ACTIVE || status == OnboardingStatus.CANCELLED) {
            throw new IllegalStateException("onboarding case is terminal");
        }
        switch (action) {
            case START -> {
                if (!applicationAccepted) {
                    throw new IllegalStateException("application must be accepted first");
                }
                status = OnboardingStatus.IN_PROGRESS;
            }
            case VERIFY_DOCUMENTS -> {
                requireStarted();
                documentsVerified = true;
                ready();
            }
            case PROVISION_ACCESS -> {
                requireStarted();
                accessProvisioned = true;
                ready();
            }
            case ACTIVATE -> {
                if (status != OnboardingStatus.READY || employeeId == null) {
                    throw new IllegalStateException(
                            "onboarding requires an employee, verified documents and provisioned access");
                }
                status = OnboardingStatus.ACTIVE;
                activatedAt = Objects.requireNonNull(now, "now is required");
            }
            case CANCEL -> status = OnboardingStatus.CANCELLED;
        }
    }

    private void requireStarted() {
        if (status != OnboardingStatus.IN_PROGRESS && status != OnboardingStatus.READY) {
            throw new IllegalStateException("onboarding must be started");
        }
    }

    private void ready() {
        if (status != OnboardingStatus.DRAFT && documentsVerified && accessProvisioned) {
            status = OnboardingStatus.READY;
        }
    }

    private static String text(String value, String field, int limit) {
        if (value == null
                || value.isBlank()
                || value.length() > limit
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return value.trim();
    }

    private static String optional(String value, int limit) {
        return value == null || value.isBlank() ? null : text(value, "notes", limit);
    }

    public UUID getApplicationId() { return applicationId; }
    public UUID getEmployeeId() { return employeeId; }
    public UUID getOwnerUserId() { return ownerUserId; }
    public boolean isApplicationAccepted() { return applicationAccepted; }
    public String getNameEn() { return nameEn; }
    public String getNameAr() { return nameAr; }
    public String getNotes() { return notes; }
    public OnboardingStatus getStatus() { return status; }
    public boolean isDocumentsVerified() { return documentsVerified; }
    public boolean isAccessProvisioned() { return accessProvisioned; }
    public Instant getActivatedAt() { return activatedAt; }
}
