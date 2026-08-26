package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.TerminationAccessTiming;
import com.ikal.ops.hr.domain.TerminationCase;
import com.ikal.ops.hr.domain.TerminationRevocationStatus;
import com.ikal.ops.hr.repository.*;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.payroll.repository.SalaryProfileRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.dto.RevokeSessionsResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.service.SessionRevocationService;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TerminationWorkflowServiceTest {
  @Mock EmployeeRepository employees; @Mock EmployeeAssignmentRepository assignments;
  @Mock EmployeeDocumentRepository documents; @Mock HRRequestRepository requests;
  @Mock HRRequestMessageRepository messages; @Mock OnboardingCaseRepository onboardings;
  @Mock TerminationCaseRepository terminations; @Mock HRCommandReceiptRepository receipts;
  @Mock OutboxEventRepository outbox; @Mock PermissionService permissions; @Mock AuditService audit;
  @Mock SalaryProfileRepository salaryProfiles; @Mock AppUserRepository appUsers; @Mock SessionRevocationService revocation;
  private HRWorkflowService service; private CurrentUser actor; private UUID companyId; private UUID employeeId;

  @BeforeEach void setUp() {
    companyId=UUID.randomUUID(); employeeId=UUID.randomUUID(); actor=new CurrentUser(UUID.randomUUID(),companyId,"checker",Set.of("hr.employee.manage","security.user.manage"),Set.of());
    service=new HRWorkflowService(employees,assignments,documents,requests,messages,onboardings,terminations,receipts,outbox,permissions,audit,Clock.fixed(Instant.parse("2026-08-23T12:00:00Z"),ZoneOffset.UTC));
    ReflectionTestUtils.setField(service,"salaryProfiles",salaryProfiles); ReflectionTestUtils.setField(service,"appUsers",appUsers); ReflectionTestUtils.setField(service,"sessionRevocation",revocation);
    when(receipts.findByCompanyIdAndKey(any(),any())).thenReturn(Optional.empty());
  }

  @Test void immediateApprovalRevokesSessionsBeforeEffectiveDate() {
    TerminationCase value=caseAt(TerminationAccessTiming.IMMEDIATE,Instant.parse("2026-08-30T12:00:00Z")); Employee employee=employee(); AppUser account=new AppUser(companyId,"employee@example.com","Employee"); UUID userId=UUID.randomUUID(); ReflectionTestUtils.setField(account,"id",userId);
    when(terminations.findByIdAndIkalCompanyIdAndDeletedAtIsNull(value.getId(),companyId)).thenReturn(Optional.of(value)); when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employeeId,companyId)).thenReturn(Optional.of(employee)); when(appUsers.findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(companyId,"employee@example.com")).thenReturn(Optional.of(account)); when(revocation.revokeAll(userId)).thenReturn(new RevokeSessionsResponse(2,Instant.parse("2026-08-23T12:00:00Z")));
    var response=service.approveTermination(value.getId(),"approve-key-123",actor);
    assertThat(response.revocationStatus()).isEqualTo(TerminationRevocationStatus.COMPLETED); assertThat(response.revokedSessions()).isEqualTo(2); verify(revocation).revokeAll(userId);
  }

  @Test void scheduledExecutionTerminatesEmployeeAndRevokesSessionsAtEffectiveTime() {
    TerminationCase value=caseAt(TerminationAccessTiming.AT_EFFECTIVE_DATE,Instant.parse("2026-08-23T12:00:00Z")); value.approve(UUID.randomUUID(),Instant.parse("2026-08-22T12:00:00Z")); Employee employee=employee(); AppUser account=new AppUser(companyId,"employee@example.com","Employee"); UUID userId=UUID.randomUUID(); ReflectionTestUtils.setField(account,"id",userId);
    when(terminations.findByIdAndIkalCompanyIdAndDeletedAtIsNull(value.getId(),companyId)).thenReturn(Optional.of(value)); when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employeeId,companyId)).thenReturn(Optional.of(employee)); when(appUsers.findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(companyId,"employee@example.com")).thenReturn(Optional.of(account)); when(revocation.revokeAll(userId)).thenReturn(new RevokeSessionsResponse(1,Instant.parse("2026-08-23T12:00:00Z")));
    var response=service.executeTermination(value.getId(),"execute-key-123",actor);
    assertThat(response.status().name()).isEqualTo("EXECUTED"); assertThat(employee.getStatus().name()).isEqualTo("TERMINATED"); assertThat(response.revocationStatus()).isEqualTo(TerminationRevocationStatus.COMPLETED);
  }

  private TerminationCase caseAt(TerminationAccessTiming timing,Instant effective){TerminationCase value=new TerminationCase(companyId,employeeId,"Reason","سبب",effective,timing,true,true,true,true,new BigDecimal("12500.0000"),"SAR");value.markCreated(UUID.randomUUID());ReflectionTestUtils.setField(value,"id",UUID.randomUUID());return value;}
  private Employee employee(){Employee value=new Employee(companyId,UUID.randomUUID(),null,"E-1","Employee","موظف","+966500000001","employee@example.com",LocalDate.of(2020,1,1));ReflectionTestUtils.setField(value,"id",employeeId);return value;}
}
