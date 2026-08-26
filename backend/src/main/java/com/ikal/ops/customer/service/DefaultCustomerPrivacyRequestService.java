package com.ikal.ops.customer.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.PrivacyRequest;
import com.ikal.ops.customer.dto.CreateCustomerPrivacyRequestRequest;
import com.ikal.ops.customer.dto.CustomerPrivacyRequestResponse;
import com.ikal.ops.customer.dto.ResolvePrivacyRequestRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.customer.repository.PrivacyRequestRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerPrivacyRequestService implements CustomerPrivacyRequestService {
    private final CustomerRepository customerRepository;
    private final PrivacyRequestRepository privacyRequestRepository;
    private final CustomerManagementPermissionPolicy permissionPolicy;
    private final AuditService auditService;

    public DefaultCustomerPrivacyRequestService(
            CustomerRepository customerRepository,
            PrivacyRequestRepository privacyRequestRepository,
            CustomerManagementPermissionPolicy permissionPolicy,
            AuditService auditService) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.privacyRequestRepository = Objects.requireNonNull(
                privacyRequestRepository, "privacyRequestRepository is required");
        this.permissionPolicy = Objects.requireNonNull(
                permissionPolicy, "permissionPolicy is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerPrivacyRequestResponse> listOwn(CurrentUser user) {
        Customer customer = requireOwnCustomer(user);
        return privacyRequestRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderBySubmittedAtDesc(customer.getId())
                .stream()
                .map(CustomerPrivacyRequestResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public CustomerPrivacyRequestResponse submitOwn(
            CreateCustomerPrivacyRequestRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Customer customer = requireOwnCustomer(user);
        PrivacyRequest saved = privacyRequestRepository.saveAndFlush(
                new PrivacyRequest(
                        customer.getId(), request.requestType(), request.notes(), user.userId()));
        audit(user, saved, "customer.privacy.request.submitted", false);
        return CustomerPrivacyRequestResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerPrivacyRequestResponse> listForCustomer(UUID customerId, CurrentUser user) {
        Customer customer = requireManagedCustomer(customerId, user);
        return privacyRequestRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderBySubmittedAtDesc(customer.getId())
                .stream()
                .map(CustomerPrivacyRequestResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerPrivacyRequestResponse getForCustomer(
            UUID customerId, UUID requestId, CurrentUser user) {
        return CustomerPrivacyRequestResponse.from(requireManagedRequest(customerId, requestId, user));
    }

    @Override
    @Transactional
    public CustomerPrivacyRequestResponse resolve(
            UUID customerId,
            UUID requestId,
            ResolvePrivacyRequestRequest request,
            CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        PrivacyRequest stored = requireManagedRequest(customerId, requestId, user);
        stored.resolve(
                request.outcome(),
                request.reason(),
                request.notes(),
                request.auditAcknowledged(),
                request.version(),
                user.userId());
        PrivacyRequest saved = privacyRequestRepository.save(stored);
        audit(user, saved, "customer.privacy.request.resolved", true);
        return CustomerPrivacyRequestResponse.from(saved);
    }

    private Customer requireOwnCustomer(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        return customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
    }

    private Customer requireManagedCustomer(UUID customerId, CurrentUser user) {
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(user, "user is required");
        permissionPolicy.requirePrivacyManage(user);
        return customerRepository.findByIdAndDeletedAtIsNull(customerId)
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
    }

    private PrivacyRequest requireManagedRequest(UUID customerId, UUID requestId, CurrentUser user) {
        Customer customer = requireManagedCustomer(customerId, user);
        PrivacyRequest request = privacyRequestRepository.findByIdAndDeletedAtIsNull(
                        Objects.requireNonNull(requestId, "requestId is required"))
                .filter(candidate -> candidate.belongsToCustomer(customer.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("privacy_request"));
        if (!customer.getIkalCompanyId().equals(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("privacy_request");
        }
        return request;
    }

    private void audit(
            CurrentUser user, PrivacyRequest request, String action, boolean includeOutcome) {
        AuditCommand command = AuditCommand.of(
                user.ikalCompanyId(),
                null,
                user.userId(),
                action,
                "PRIVACY_REQUEST",
                request.getId());
        if (includeOutcome && request.getOutcome() != null) {
            command = command.withDetails(
                    "{\"requestType\":\"" + request.getRequestType().name()
                            + "\",\"outcome\":\"" + request.getOutcome().name()
                            + "\",\"auditAcknowledged\":true}");
        } else {
            command = command.withDetails(
                    "{\"requestType\":\"" + request.getRequestType().name() + "\"}");
        }
        auditService.record(command);
    }
}
