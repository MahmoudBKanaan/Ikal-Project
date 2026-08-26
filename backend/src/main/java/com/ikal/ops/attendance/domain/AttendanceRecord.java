package com.ikal.ops.attendance.domain;
import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;import java.time.*;import java.util.*;
@Entity @Table(name="attendance_records")
public class AttendanceRecord extends IkalScopedEntity {
 @Column(name="employee_id",nullable=false,updatable=false) private UUID employeeId;
 @Column(name="shift_id",nullable=false,updatable=false) private UUID shiftId;
 @Column(name="work_date",nullable=false,updatable=false) private LocalDate workDate;
 @Column(name="check_in_event_id",nullable=false,updatable=false) private UUID checkInEventId;
 @Column(name="check_out_event_id") private UUID checkOutEventId;
 @Column(name="check_in_at",nullable=false,updatable=false) private Instant checkInAt;
 @Column(name="check_out_at") private Instant checkOutAt;
 @Column(name="approved_correction_id") private UUID approvedCorrectionId;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private AttendanceRecordStatus status;
 protected AttendanceRecord(){}
 public AttendanceRecord(UUID companyId,UUID employeeId,UUID shiftId,LocalDate workDate,UUID eventId,Instant at){super(companyId);this.employeeId=Objects.requireNonNull(employeeId);this.shiftId=Objects.requireNonNull(shiftId);this.workDate=Objects.requireNonNull(workDate);this.checkInEventId=Objects.requireNonNull(eventId);this.checkInAt=Objects.requireNonNull(at);this.status=AttendanceRecordStatus.OPEN;}
 public void checkOut(UUID eventId,Instant at){if(status!=AttendanceRecordStatus.OPEN)throw new IllegalStateException("attendance record is already closed");if(!Objects.requireNonNull(at).isAfter(checkInAt))throw new IllegalArgumentException("checkout must be after check-in");this.checkOutEventId=Objects.requireNonNull(eventId);this.checkOutAt=at;this.status=AttendanceRecordStatus.CLOSED;}
 public void applyApprovedCorrection(UUID correctionId){this.approvedCorrectionId=Objects.requireNonNull(correctionId);}
 public UUID getEmployeeId(){return employeeId;} public UUID getShiftId(){return shiftId;} public LocalDate getWorkDate(){return workDate;} public UUID getCheckInEventId(){return checkInEventId;} public UUID getCheckOutEventId(){return checkOutEventId;} public Instant getCheckInAt(){return checkInAt;} public Instant getCheckOutAt(){return checkOutAt;} public UUID getApprovedCorrectionId(){return approvedCorrectionId;} public AttendanceRecordStatus getStatus(){return status;}
}
