package com.ikal.ops.hr.service;

import com.ikal.ops.audit.*;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.*;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.dto.HRWorkflowDtos.HRRequestSubmissionRequest;
import com.ikal.ops.hr.repository.*;
import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.domain.*;
import com.ikal.ops.security.repository.AppUserRepository;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeHRRequestSubmissionService {
  private final HRRequestRepository requests; private final HRRequestHistoryRepository history;
  private final EmployeeRepository employees; private final AppUserRepository users;
  private final OutboxEventRepository outbox; private final AuditService audit; private final Clock clock;
  @org.springframework.beans.factory.annotation.Autowired
  public EmployeeHRRequestSubmissionService(HRRequestRepository requests,HRRequestHistoryRepository history,
      EmployeeRepository employees,AppUserRepository users,OutboxEventRepository outbox,AuditService audit){this(requests,history,employees,users,outbox,audit,Clock.systemUTC());}
  EmployeeHRRequestSubmissionService(HRRequestRepository requests,HRRequestHistoryRepository history,
      EmployeeRepository employees,AppUserRepository users,OutboxEventRepository outbox,AuditService audit,Clock clock){this.requests=Objects.requireNonNull(requests);this.history=Objects.requireNonNull(history);this.employees=Objects.requireNonNull(employees);this.users=Objects.requireNonNull(users);this.outbox=Objects.requireNonNull(outbox);this.audit=Objects.requireNonNull(audit);this.clock=Objects.requireNonNull(clock);}
  @Transactional public HRRequestResponse submit(HRRequestSubmissionRequest command,CurrentUser actor){CurrentUser user=Objects.requireNonNull(actor);AppUser account=users.findAccessibleById(user.userId(),user.ikalCompanyId()).filter(value->value.getUserType()==UserType.EMPLOYEE).orElseThrow(()->NotFoundOrAccessDeniedException.forResource("employee"));Employee employee=employees.findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(user.ikalCompanyId(),account.getEmail()).orElseThrow(()->NotFoundOrAccessDeniedException.forResource("employee"));HRRequest value=new HRRequest(user.ikalCompanyId(),employee.getId(),command.type(),command.title(),command.description());value.markCreated(user.userId());requests.save(value);Instant now=clock.instant();HRRequestHistory submitted=new HRRequestHistory(user.ikalCompanyId(),value.getId(),null,HRRequestStatus.PENDING,"SUBMITTED",user.userId(),"Employee submitted request",now);submitted.markCreated(user.userId());history.save(submitted);outbox.save(new OutboxEvent("HRRequest",value.getId(),"HR.RequestNotificationRequested","{\"requestId\":\""+value.getId()+"\",\"status\":\"PENDING\"}"));audit.record(AuditCommand.of(user.ikalCompanyId(),employee.getLegalEntityId(),employee.getBrandId(),user.userId(),"hr.request.submitted","HR_REQUEST",value.getId()));return new HRRequestResponse(value.getId(),value.getEmployeeId(),value.getType(),value.getTitle(),value.getDescription(),value.getStatus(),null,value.getCreatedAt(),null);}
}
