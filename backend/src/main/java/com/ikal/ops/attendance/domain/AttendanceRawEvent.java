package com.ikal.ops.attendance.domain;
import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;import java.time.*;import java.util.*;
@Entity @Table(name="attendance_raw_events")
public class AttendanceRawEvent extends IkalScopedEntity {
 @Column(name="employee_id",nullable=false,updatable=false) private UUID employeeId;
 @Column(name="shift_id",nullable=false,updatable=false) private UUID shiftId;
 @Enumerated(EnumType.STRING) @Column(name="event_type",nullable=false,updatable=false) private AttendanceEventType eventType;
 @Column(name="occurred_at",nullable=false,updatable=false) private Instant occurredAt;
 @Enumerated(EnumType.STRING) @Column(nullable=false,updatable=false) private AttendanceEventSource source;
 @Column(name="actor_user_id",nullable=false,updatable=false) private UUID actorUserId;
 protected AttendanceRawEvent(){}
 public AttendanceRawEvent(UUID companyId,UUID employeeId,UUID shiftId,AttendanceEventType type,Instant occurredAt,AttendanceEventSource source,UUID actor){super(companyId);this.employeeId=Objects.requireNonNull(employeeId);this.shiftId=Objects.requireNonNull(shiftId);this.eventType=Objects.requireNonNull(type);this.occurredAt=Objects.requireNonNull(occurredAt);this.source=Objects.requireNonNull(source);this.actorUserId=Objects.requireNonNull(actor);}
 public UUID getEmployeeId(){return employeeId;} public UUID getShiftId(){return shiftId;} public AttendanceEventType getEventType(){return eventType;} public Instant getOccurredAt(){return occurredAt;} public AttendanceEventSource getSource(){return source;} public UUID getActorUserId(){return actorUserId;}
}
