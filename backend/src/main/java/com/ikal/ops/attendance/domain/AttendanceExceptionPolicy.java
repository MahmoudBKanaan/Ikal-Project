package com.ikal.ops.attendance.domain;
import java.time.*;import java.util.*;
public final class AttendanceExceptionPolicy {private AttendanceExceptionPolicy(){}
 public static List<String> evaluate(AttendanceRecord record,AttendanceShift shift,Instant effectiveIn,Instant effectiveOut,Instant now){var window=shift.window(record.getWorkDate());List<String> exceptions=new ArrayList<>();if(effectiveIn.isAfter(window.scheduledStart().plus(Duration.ofMinutes(5))))exceptions.add("LATE_CHECK_IN");if(effectiveOut==null&&now.isAfter(window.scheduledEnd().plus(Duration.ofMinutes(30))))exceptions.add("MISSED_CHECKOUT");if(effectiveOut!=null&&effectiveOut.isBefore(window.scheduledEnd().minus(Duration.ofMinutes(5))))exceptions.add("EARLY_CHECK_OUT");return List.copyOf(exceptions);}
}
