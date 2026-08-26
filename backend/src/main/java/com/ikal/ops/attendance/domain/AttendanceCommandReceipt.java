package com.ikal.ops.attendance.domain;
import jakarta.persistence.*;import java.time.*;import java.util.*;
@Entity @Table(name="attendance_command_receipts")
public class AttendanceCommandReceipt {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="ikal_company_id",nullable=false,updatable=false) private UUID ikalCompanyId;
 @Column(name="idempotency_key",nullable=false,updatable=false,length=128) private String idempotencyKey;
 @Column(nullable=false,updatable=false,length=80) private String operation;
 @Column(nullable=false,updatable=false,length=64) private String fingerprint;
 @Column(name="resource_id",nullable=false,updatable=false) private UUID resourceId;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
 protected AttendanceCommandReceipt(){}
 public AttendanceCommandReceipt(UUID companyId,String key,String operation,String fingerprint,UUID resourceId,Instant at){this.ikalCompanyId=companyId;this.idempotencyKey=key;this.operation=operation;this.fingerprint=fingerprint;this.resourceId=resourceId;this.createdAt=at;}
 public String getOperation(){return operation;} public String getFingerprint(){return fingerprint;} public UUID getResourceId(){return resourceId;}
}
