package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.PrivacyRequest;
import com.ikal.ops.customer.domain.PrivacyRequestOutcome;
import com.ikal.ops.customer.domain.PrivacyRequestStatus;
import com.ikal.ops.customer.domain.PrivacyRequestType;
import com.ikal.ops.customer.dto.CreateCustomerPrivacyRequestRequest;
import com.ikal.ops.customer.dto.CustomerPrivacyRequestResponse;
import com.ikal.ops.customer.dto.ResolvePrivacyRequestRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.customer.repository.PrivacyRequestRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerPrivacyRequestServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private PrivacyRequestRepository privacyRequestRepository;
    @Mock private CustomerManagementPermissionPolicy permissionPolicy;
    @Mock private AuditService auditService;

    private DefaultCustomerPrivacyRequestService service;
    @Mock private Customer customer;

    private CurrentUser manager;
    private CurrentUser customerUser;
    private UUID customerId;
    private UUID companyId;

    @BeforeEach
    void setUp() {
        service = new DefaultCustomerPrivacyRequestService(
                customerRepository, privacyRequestRepository, permissionPolicy, auditService);
        companyId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        manager = new CurrentUser(UUID.randomUUID(), companyId, "privacy-manager",
                Set.of("customer.privacy.manage"), Set.of());
        customerUser = new CurrentUser(UUID.randomUUID(), companyId, "customer",
                Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(customer.getId()).thenReturn(customerId);
        org.mockito.Mockito.lenient().when(customer.getIkalCompanyId()).thenReturn(companyId);
    }

    @Test
    void concealsMissingAndCrossCompanyCustomersOnManagementList() {
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.listForCustomer(customerId, manager))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        CurrentUser outsider = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(),
                "other", Set.of("customer.privacy.manage"), Set.of());
        assertThatThrownBy(() -> service.listForCustomer(customerId, outsider))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(privacyRequestRepository, never())
                .findAllByCustomerIdAndDeletedAtIsNullOrderBySubmittedAtDesc(any());
    }

    @Test
    void submitsOwnRequestAndAuditsWithoutPayloadText() {
        Customer owned = new Customer(companyId, customerUser.userId(), "سارة العتيبي",
                "+966500000050", "sara@ikal.test");
        ReflectionTestUtils.setField(owned, "id", customerId);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(customerUser.userId()))
                .thenReturn(Optional.of(owned));
        when(privacyRequestRepository.saveAndFlush(any(PrivacyRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerPrivacyRequestResponse response = service.submitOwn(
                new CreateCustomerPrivacyRequestRequest(PrivacyRequestType.EXPORT, "Need a copy"),
                customerUser);

        assertThat(response.requestType()).isEqualTo(PrivacyRequestType.EXPORT);
        assertThat(response.status()).isEqualTo(PrivacyRequestStatus.SUBMITTED);
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("customer.privacy.request.submitted");
        assertThat(audit.getValue().detailsJson()).doesNotContain("Need a copy");
    }

    @Test
    void resolvesOpenRequestWithApprovedOutcomeAndAuditAcknowledgement() {
        UUID requestId = UUID.randomUUID();
        PrivacyRequest request = new PrivacyRequest(
                customerId, PrivacyRequestType.DELETION, "Please delete", customerUser.userId());
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(privacyRequestRepository.findByIdAndDeletedAtIsNull(requestId))
                .thenReturn(Optional.of(request));
        when(privacyRequestRepository.save(request)).thenReturn(request);

        CustomerPrivacyRequestResponse response = service.resolve(
                customerId,
                requestId,
                new ResolvePrivacyRequestRequest(
                        PrivacyRequestOutcome.COMPLETED, "Retention cleared", "Done", true, 0L),
                manager);

        assertThat(response.status()).isEqualTo(PrivacyRequestStatus.RESOLVED);
        assertThat(response.outcome()).isEqualTo(PrivacyRequestOutcome.COMPLETED);
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(auditService).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("customer.privacy.request.resolved");
        assertThat(audit.getValue().detailsJson())
                .contains("COMPLETED")
                .contains("auditAcknowledged")
                .doesNotContain("Please delete");
        verify(permissionPolicy).requirePrivacyManage(manager);
    }

    @Test
    void rejectsResolveWithoutAuditAcknowledgement() {
        UUID requestId = UUID.randomUUID();
        PrivacyRequest request = new PrivacyRequest(
                customerId, PrivacyRequestType.EXPORT, null, customerUser.userId());
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(privacyRequestRepository.findByIdAndDeletedAtIsNull(requestId))
                .thenReturn(Optional.of(request));

        assertThatThrownBy(() -> service.resolve(
                        customerId,
                        requestId,
                        new ResolvePrivacyRequestRequest(
                                PrivacyRequestOutcome.REJECTED, "Not eligible", null, false, 0L),
                        manager))
                .isInstanceOf(BusinessRuleException.class);
        verify(privacyRequestRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void listsManagementRequestsForInScopeCustomer() {
        PrivacyRequest request = new PrivacyRequest(
                customerId, PrivacyRequestType.ANONYMIZATION, null, customerUser.userId());
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(privacyRequestRepository.findAllByCustomerIdAndDeletedAtIsNullOrderBySubmittedAtDesc(
                        customerId))
                .thenReturn(List.of(request));

        assertThat(service.listForCustomer(customerId, manager)).hasSize(1);
        verify(permissionPolicy).requirePrivacyManage(manager);
    }
}
