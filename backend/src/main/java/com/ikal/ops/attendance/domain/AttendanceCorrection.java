package com.ikal.ops.attendance.domain;
import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;import java.time.*;import java.util.*;
@Entity @Table(name="attendance_corrections")
public class AttendanceCorrection extends IkalScopedEntity {
 @Column(name="attendance_record_id",nullable=false,updatable=false) private UUID attendanceRecordId;
 @Column(name="proposed_check_in_at",updatable=false) private Instant proposedCheckInAt;
 @Column(name="proposed_check_out_at",updatable=false) private Instant proposedCheckOutAt;
 @Column(name="request_reason",nullable=false,updatable=false,length=1000) private String requestReason;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private AttendanceCorrectionStatus status;
 @Column(name="decided_by") private UUID decidedBy; @Column(name="decided_at") private Instant decidedAt;
 @Column(name="decision_reason",length=1000) private String decisionReason;
 protected AttendanceCorrection(){}
 public AttendanceCorrection(UUID companyId,UUID recordId,Instant checkIn,Instant checkOut,String reason){super(companyId);if(checkIn==null&&checkOut==null)throw new IllegalArgumentException("a correction must propose a time");this.attendanceRecordId=Objects.requireNonNull(recordId);this.proposedCheckInAt=checkIn;this.proposedCheckOutAt=checkOut;this.requestReason=reason(reason);this.status=AttendanceCorrectionStatus.PENDING;}
 public void approve(UUID actor,Instant at,String reason){decide(AttendanceCorrectionStatus.APPROVED,actor,at,reason);} public void reject(UUID actor,Instant at,String reason){decide(AttendanceCorrectionStatus.REJECTED,actor,at,reason);}
 private void decide(AttendanceCorrectionStatus target,UUID actor,Instant at,String reason){if(status!=AttendanceCorrectionStatus.PENDING)throw new IllegalStateException("attendance correction is already decided");this.status=target;this.decidedBy=Objects.requireNonNull(actor);this.decidedAt=Objects.requireNonNull(at);this.decisionReason=reason(reason);}
 private static String reason(String value){if(value==null||value.isBlank()||value.codePointCount(0,value.length())>1000)throw new IllegalArgumentException("reason is invalid");return value.trim();}
 public UUID getAttendanceRecordId(){return attendanceRecordId;} public Instant getProposedCheckInAt(){return proposedCheckInAt;} public Instant getProposedCheckOutAt(){return proposedCheckOutAt;} public String getRequestReason(){return requestReason;} public AttendanceCorrectionStatus getStatus(){return status;} public UUID getDecidedBy(){return decidedBy;} public Instant getDecidedAt(){return decidedAt;} public String getDecisionReason(){return decisionReason;}
}
