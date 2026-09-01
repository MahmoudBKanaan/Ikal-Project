package com.ikal.ops.attendance.service;

import static com.ikal.ops.attendance.dto.AttendanceDtos.CheckInRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.attendance.domain.AttendanceEventSource;
import com.ikal.ops.attendance.repository.AttendanceCommandReceiptRepository;
import com.ikal.ops.attendance.repository.AttendanceCorrectionRepository;
import com.ikal.ops.attendance.repository.AttendanceRawEventRepository;
import com.ikal.ops.attendance.repository.AttendanceRecordRepository;
import com.ikal.ops.attendance.repository.AttendanceShiftRepository;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AttendanceServiceTest {
    private final UUID companyId = UUID.randomUUID();
    private final UUID employeeId = UUID.randomUUID();
    private final CurrentUser user = new CurrentUser(
            UUID.randomUUID(), companyId, "attendance-manager", Set.of("hr.attendance.manage"), Set.of());
    private final AttendanceShiftRepository shifts = mock(AttendanceShiftRepository.class);
    private final AttendanceRawEventRepository rawEvents = mock(AttendanceRawEventRepository.class);
    private final AttendanceRecordRepository records = mock(AttendanceRecordRepository.class);
    private final AttendanceCorrectionRepository corrections = mock(AttendanceCorrectionRepository.class);
    private final AttendanceCommandReceiptRepository receipts = mock(AttendanceCommandReceiptRepository.class);
    private final EmployeeRepository employees = mock(EmployeeRepository.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final AuditService audit = mock(AuditService.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-08-29T12:00:00Z"), ZoneOffset.UTC);
    private final AttendanceService service = new AttendanceService(
            shifts, rawEvents, records, corrections, receipts, employees, permissions, audit, clock);

    @Test
    void historicalRecordsRemainReadableWhenEmployeeIsOnLeave() {
        Employee employee = mock(Employee.class);
        when(employee.getStatus()).thenReturn(EmployeeStatus.ON_LEAVE);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employeeId, companyId))
                .thenReturn(Optional.of(employee));
        when(records.findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByWorkDateDesc(
                        companyId, employeeId))
                .thenReturn(List.of());

        assertThat(service.employeeRecords(employeeId, user)).isEmpty();

        verify(records).findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByWorkDateDesc(
                companyId, employeeId);
    }

    @Test
    void checkInStillRequiresAnActiveEmployee() {
        Employee employee = mock(Employee.class);
        when(employee.getStatus()).thenReturn(EmployeeStatus.ON_LEAVE);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employeeId, companyId))
                .thenReturn(Optional.of(employee));
        CheckInRequest request = new CheckInRequest(
                employeeId,
                UUID.randomUUID(),
                LocalDate.of(2026, 8, 29),
                Instant.parse("2026-08-29T09:00:00Z"),
                AttendanceEventSource.MANAGEMENT);

        assertThatThrownBy(() -> service.checkIn(request, "attendance-key-0001", user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("employee is inactive");
    }
}
