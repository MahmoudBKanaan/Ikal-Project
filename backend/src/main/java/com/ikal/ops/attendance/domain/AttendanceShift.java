package com.ikal.ops.attendance.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity @Table(name="attendance_shifts")
public class AttendanceShift extends IkalScopedEntity {
 @Column(nullable=false,length=80) private String code;
 @Column(name="name_en",nullable=false) private String nameEn;
 @Column(name="name_ar",nullable=false) private String nameAr;
 @Column(name="start_local_time",nullable=false) private LocalTime startLocalTime;
 @Column(name="end_local_time",nullable=false) private LocalTime endLocalTime;
 @Column(nullable=false,length=80) private String timezone;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private AttendanceShiftStatus status;
 protected AttendanceShift(){}
 public AttendanceShift(UUID companyId,String code,String nameEn,String nameAr,LocalTime start,LocalTime end){super(companyId);update(code,nameEn,nameAr,start,end,AttendanceShiftStatus.ACTIVE);this.timezone="Asia/Riyadh";}
 public void update(String code,String nameEn,String nameAr,LocalTime start,LocalTime end,AttendanceShiftStatus status){this.code=text(code,"code",80).toUpperCase(Locale.ROOT);this.nameEn=text(nameEn,"nameEn",255);this.nameAr=text(nameAr,"nameAr",255);this.startLocalTime=Objects.requireNonNull(start);this.endLocalTime=Objects.requireNonNull(end);if(start.equals(end))throw new IllegalArgumentException("shift start and end must differ");this.status=Objects.requireNonNull(status);if(timezone==null)this.timezone="Asia/Riyadh";}
 public ShiftWindow window(LocalDate workDate){ZoneId zone=ZoneId.of(timezone);ZonedDateTime start=Objects.requireNonNull(workDate).atTime(startLocalTime).atZone(zone);ZonedDateTime end=workDate.atTime(endLocalTime).atZone(zone);if(!end.isAfter(start))end=end.plusDays(1);return new ShiftWindow(start.toInstant(),end.toInstant(),end.toLocalDate().isAfter(workDate));}
 private static String text(String value,String field,int max){if(value==null||value.isBlank()||value.codePointCount(0,value.length())>max)throw new IllegalArgumentException(field+" is invalid");return value.trim();}
 public String getCode(){return code;} public String getNameEn(){return nameEn;} public String getNameAr(){return nameAr;} public LocalTime getStartLocalTime(){return startLocalTime;} public LocalTime getEndLocalTime(){return endLocalTime;} public String getTimezone(){return timezone;} public AttendanceShiftStatus getStatus(){return status;}
 public record ShiftWindow(Instant scheduledStart,Instant scheduledEnd,boolean crossesMidnight){}
}
