package com.ikal.ops.hr.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "termination_cases")
public class TerminationCase extends IkalScopedEntity {
  @Column(name = "employee_id", nullable = false, updatable = false) private UUID employeeId;
  @Column(name = "reason_en", nullable = false, length = 1000) private String reasonEn;
  @Column(name = "reason_ar", nullable = false, length = 1000) private String reasonAr;
  @Column(name = "effective_at", nullable = false) private Instant effectiveAt;
  @Enumerated(EnumType.STRING) @Column(name = "access_timing", nullable = false, length = 30) private TerminationAccessTiming accessTiming;
  @Column(name = "assignments_closed", nullable = false) private boolean assignmentsClosed;
  @Column(name = "documents_reviewed", nullable = false) private boolean documentsReviewed;
  @Column(name = "assets_returned", nullable = false) private boolean assetsReturned;
  @Column(name = "open_requests_resolved", nullable = false) private boolean openRequestsResolved;
  @Column(name = "final_calculation_amount", nullable = false, precision = 19, scale = 4) private BigDecimal finalCalculationAmount;
  @Column(name = "final_calculation_currency", nullable = false, length = 3) private String finalCalculationCurrency;
  @Enumerated(EnumType.STRING) @Column(name = "revocation_status", nullable = false, length = 30) private TerminationRevocationStatus revocationStatus;
  @Column(name = "revoked_sessions", nullable = false) private int revokedSessions;
  @Column(name = "revoked_at") private Instant revokedAt;
  @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 20) private TerminationStatus status;
  @Column(name = "approved_by") private UUID approvedBy;
  @Column(name = "approved_at") private Instant approvedAt;
  @Column(name = "executed_by") private UUID executedBy;
  @Column(name = "executed_at") private Instant executedAt;

  protected TerminationCase() {}

  public TerminationCase(UUID companyId, UUID employeeId, String reasonEn, String reasonAr,
      Instant effectiveAt, TerminationAccessTiming accessTiming, boolean assignmentsClosed,
      boolean documentsReviewed, boolean assetsReturned, boolean openRequestsResolved,
      BigDecimal finalCalculationAmount, String finalCalculationCurrency) {
    super(companyId);
    this.employeeId = Objects.requireNonNull(employeeId);
    this.reasonEn = text(reasonEn, "reasonEn");
    this.reasonAr = text(reasonAr, "reasonAr");
    this.effectiveAt = Objects.requireNonNull(effectiveAt);
    this.accessTiming = Objects.requireNonNull(accessTiming);
    this.assignmentsClosed = assignmentsClosed;
    this.documentsReviewed = documentsReviewed;
    this.assetsReturned = assetsReturned;
    this.openRequestsResolved = openRequestsResolved;
    this.finalCalculationAmount = Objects.requireNonNull(finalCalculationAmount).setScale(4);
    this.finalCalculationCurrency = Objects.requireNonNull(finalCalculationCurrency).toUpperCase();
    this.revocationStatus = TerminationRevocationStatus.PENDING;
    this.status = TerminationStatus.DRAFT;
  }

  public TerminationCase(UUID companyId, UUID employeeId, String reasonEn, String reasonAr, Instant effectiveAt) {
    this(companyId, employeeId, reasonEn, reasonAr, effectiveAt,
        TerminationAccessTiming.AT_EFFECTIVE_DATE, true, true, true, true,
        BigDecimal.ZERO, "SAR");
  }

  public void approve(UUID actor, Instant now) {
    if (status != TerminationStatus.DRAFT) throw new IllegalStateException("only draft termination can be approved");
    if (Objects.equals(actor, getCreatedBy())) throw new IllegalStateException("termination requires a different approver");
    if (!checklistComplete()) throw new IllegalStateException("termination checklist is incomplete");
    approvedBy = Objects.requireNonNull(actor);
    approvedAt = Objects.requireNonNull(now);
    status = TerminationStatus.APPROVED;
    revocationStatus = accessTiming == TerminationAccessTiming.IMMEDIATE
        ? TerminationRevocationStatus.PENDING : TerminationRevocationStatus.SCHEDULED;
  }

  public void execute(UUID actor, Instant now) {
    if (status != TerminationStatus.APPROVED) throw new IllegalStateException("only approved termination can be executed");
    if (now.isBefore(effectiveAt)) throw new IllegalStateException("termination effective time has not arrived");
    executedBy = Objects.requireNonNull(actor);
    executedAt = now;
    status = TerminationStatus.EXECUTED;
  }

  public void recordRevocation(int count, Instant at) {
    revokedSessions = Math.max(0, count);
    revokedAt = Objects.requireNonNull(at);
    revocationStatus = TerminationRevocationStatus.COMPLETED;
  }

  public void markRevocationNotRequired() { revocationStatus = TerminationRevocationStatus.NOT_REQUIRED; }
  public boolean checklistComplete() { return assignmentsClosed && documentsReviewed && assetsReturned && openRequestsResolved; }

  private static String text(String value, String field) {
    if (value == null || value.isBlank() || value.length() > 1000 || DangerousHtmlDetection.containsDangerousHtml(value)) {
      throw new IllegalArgumentException(field + " is invalid");
    }
    return value.trim();
  }

  public UUID getEmployeeId() { return employeeId; }
  public String getReasonEn() { return reasonEn; }
  public String getReasonAr() { return reasonAr; }
  public Instant getEffectiveAt() { return effectiveAt; }
  public TerminationAccessTiming getAccessTiming() { return accessTiming; }
  public boolean isAssignmentsClosed() { return assignmentsClosed; }
  public boolean isDocumentsReviewed() { return documentsReviewed; }
  public boolean isAssetsReturned() { return assetsReturned; }
  public boolean isOpenRequestsResolved() { return openRequestsResolved; }
  public BigDecimal getFinalCalculationAmount() { return finalCalculationAmount; }
  public String getFinalCalculationCurrency() { return finalCalculationCurrency; }
  public TerminationRevocationStatus getRevocationStatus() { return revocationStatus; }
  public int getRevokedSessions() { return revokedSessions; }
  public Instant getRevokedAt() { return revokedAt; }
  public TerminationStatus getStatus() { return status; }
  public UUID getApprovedBy() { return approvedBy; }
  public Instant getApprovedAt() { return approvedAt; }
  public UUID getExecutedBy() { return executedBy; }
  public Instant getExecutedAt() { return executedAt; }
}
