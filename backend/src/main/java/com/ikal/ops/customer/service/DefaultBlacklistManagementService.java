package com.ikal.ops.customer.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.BlacklistOrderContext;
import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.BlacklistWriteRequest;
import com.ikal.ops.customer.repository.BlacklistRecordRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.repository.AppUserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultBlacklistManagementService implements BlacklistManagementService {
    private static final List<String> MANAGE_PERMISSIONS =
            List.of("blacklist.manage", "customer.manage");

    private final CustomerRepository customerRepository;
    private final AppUserRepository appUserRepository;
    private final BlacklistRecordRepository blacklistRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final Clock clock;

    @Autowired
    public DefaultBlacklistManagementService(
            CustomerRepository customerRepository,
            AppUserRepository appUserRepository,
            BlacklistRecordRepository blacklistRepository,
            PermissionService permissionService,
            AuditService auditService) {
        this(customerRepository, appUserRepository, blacklistRepository, permissionService,
                auditService, Clock.systemUTC());
    }

    DefaultBlacklistManagementService(
            CustomerRepository customerRepository,
            AppUserRepository appUserRepository,
            BlacklistRecordRepository blacklistRepository,
            PermissionService permissionService,
            AuditService auditService,
            Clock clock) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.appUserRepository = Objects.requireNonNull(
                appUserRepository, "appUserRepository is required");
        this.blacklistRepository = Objects.requireNonNull(
                blacklistRepository, "blacklistRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public BlacklistRecord create(BlacklistWriteRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        requireManage(user, request.scopeType(), request.scopeId());
        Customer customer = requireCompanyCustomer(request.customerId(), user);
        BlacklistRecord record = blacklistRepository.saveAndFlush(new BlacklistRecord(
                customer.getId(),
                request.caseName(),
                request.scopeType(),
                request.scopeId(),
                request.reasonCode(),
                request.reason(),
                request.evidence(),
                request.startsAt(),
                request.endsAt(),
                user.userId()));
        audit(user, record, "customer.blacklist.created", request.reason());
        return record;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, BlacklistCustomerIdentity> customerIdentities(
            Collection<UUID> customerIds, CurrentUser user) {
        Objects.requireNonNull(customerIds, "customerIds is required");
        Objects.requireNonNull(user, "user is required");
        if (customerIds.isEmpty()) {
            return Map.of();
        }
        return customerRepository.findAllById(customerIds).stream()
                .filter(customer -> customer.getIkalCompanyId().equals(user.ikalCompanyId()))
                .collect(Collectors.toUnmodifiableMap(
                        Customer::getId,
                        customer -> new BlacklistCustomerIdentity(
                                customer.getFullName(), customer.getEmail())));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, String> userEmails(Collection<UUID> userIds, CurrentUser user) {
        Objects.requireNonNull(userIds, "userIds is required");
        Objects.requireNonNull(user, "user is required");
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return appUserRepository.findAllById(userIds).stream()
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .collect(Collectors.toUnmodifiableMap(AppUser::getId, AppUser::getEmail));
    }

    @Override
    @Transactional
    public BlacklistRecord updateDraft(
            UUID recordId, BlacklistWriteRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        BlacklistRecord record = requireVisibleRecord(recordId, user);
        requireManage(user, record.getScopeType(), record.getScopeId());
        requireManage(user, request.scopeType(), request.scopeId());
        requireCompanyCustomer(record.getCustomerId(), user);
        try {
            record.updateDraft(
                    request.caseName(),
                    request.scopeType(),
                    request.scopeId(),
                    request.reasonCode(),
                    request.reason(),
                    request.evidence(),
                    request.startsAt(),
                    request.endsAt(),
                    user.userId());
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw BusinessRuleException.invalidTransition();
        }
        BlacklistRecord saved = blacklistRepository.save(record);
        audit(user, saved, "customer.blacklist.updated", request.reason());
        return saved;
    }

    @Override
    @Transactional
    public BlacklistRecord activate(UUID recordId, String reason, CurrentUser user) {
        BlacklistRecord record = requireVisibleRecord(recordId, user);
        requireManage(user, record.getScopeType(), record.getScopeId());
        requireActionReason(reason);
        requireCompanyCustomer(record.getCustomerId(), user);
        if (blacklistRepository.existsByCustomerIdAndScopeTypeAndScopeIdAndStatusAndDeletedAtIsNull(
                record.getCustomerId(),
                record.getScopeType(),
                record.getScopeId(),
                BlacklistStatus.ACTIVE)) {
            throw BusinessRuleException.alreadyActive();
        }
        try {
            record.activate(user.userId(), clock.instant());
        } catch (IllegalStateException ex) {
            throw BusinessRuleException.invalidTransition();
        }
        BlacklistRecord saved = blacklistRepository.save(record);
        audit(user, saved, "customer.blacklist.activated", reason);
        return saved;
    }

    @Override
    @Transactional
    public BlacklistRecord expire(UUID recordId, String reason, CurrentUser user) {
        BlacklistRecord record = requireVisibleRecord(recordId, user);
        requireManage(user, record.getScopeType(), record.getScopeId());
        requireActionReason(reason);
        requireCompanyCustomer(record.getCustomerId(), user);
        try {
            record.expire(user.userId(), clock.instant());
        } catch (IllegalStateException ex) {
            throw BusinessRuleException.invalidTransition();
        }
        BlacklistRecord saved = blacklistRepository.save(record);
        audit(user, saved, "customer.blacklist.expired", reason);
        return saved;
    }

    @Override
    @Transactional
    public BlacklistRecord restore(UUID recordId, String reason, CurrentUser user) {
        BlacklistRecord record = requireVisibleRecord(recordId, user);
        requireManage(user, record.getScopeType(), record.getScopeId());
        requireActionReason(reason);
        requireCompanyCustomer(record.getCustomerId(), user);
        try {
            record.restore(user.userId());
        } catch (IllegalStateException ex) {
            throw BusinessRuleException.invalidTransition();
        }
        BlacklistRecord saved = blacklistRepository.save(record);
        audit(user, saved, "customer.blacklist.restored", reason);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public BlacklistRecord get(UUID recordId, CurrentUser user) {
        return requireVisibleRecord(recordId, user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlacklistRecord> search(
            CurrentUser user,
            UUID customerId,
            ScopeType scopeType,
            UUID scopeId,
            BlacklistStatus status) {
        Objects.requireNonNull(user, "user is required");
        List<BlacklistRecord> records = customerId == null
                ? blacklistRepository.findAllVisibleForCompany(user.ikalCompanyId())
                : list(customerId, user);
        return records.stream()
                .filter(record -> canManage(user, record.getScopeType(), record.getScopeId()))
                .filter(record -> scopeType == null || record.getScopeType() == scopeType)
                .filter(record -> scopeId == null || record.getScopeId().equals(scopeId))
                .filter(record -> status == null || record.getStatus() == status)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlacklistRecord> list(UUID customerId, CurrentUser user) {
        Customer customer = requireCompanyCustomer(customerId, user);
        return blacklistRepository.findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        customer.getId())
                .stream()
                .filter(record -> canManage(user, record.getScopeType(), record.getScopeId()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public void requireEligibleToOrder(
            UUID customerId, BlacklistOrderContext context, CurrentUser user) {
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(context, "context is required");
        Instant now = clock.instant();
        boolean restricted = blacklistRepository
                .findAllByCustomerIdAndStatusAndDeletedAtIsNull(customerId, BlacklistStatus.ACTIVE)
                .stream()
                .anyMatch(record -> record.restrictsOrderingAt(context, now));
        if (restricted) {
            throw BusinessRuleException.customerRestricted();
        }
    }

    private Customer requireCompanyCustomer(UUID customerId, CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        return customerRepository.findByIdAndDeletedAtIsNull(
                        Objects.requireNonNull(customerId, "customerId is required"))
                .or(() -> customerRepository.findForUpdateById(customerId))
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
    }

    private BlacklistRecord requireVisibleRecord(UUID recordId, CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        BlacklistRecord record = blacklistRepository.findByIdAndDeletedAtIsNull(
                        Objects.requireNonNull(recordId, "recordId is required"))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("blacklistRecord"));
        Customer customer = customerRepository.findByIdAndDeletedAtIsNull(record.getCustomerId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("blacklistRecord"));
        if (!record.belongsToCustomer(customer.getId())
                || !canManage(user, record.getScopeType(), record.getScopeId())) {
            throw NotFoundOrAccessDeniedException.forResource("blacklistRecord");
        }
        return record;
    }

    private void requireManage(CurrentUser user, ScopeType scopeType, UUID scopeId) {
        permissionService.requireAny(
                user, MANAGE_PERMISSIONS, RequiredScope.of(scopeType, scopeId));
    }

    private boolean canManage(CurrentUser user, ScopeType scopeType, UUID scopeId) {
        RequiredScope scope = RequiredScope.of(scopeType, scopeId);
        return MANAGE_PERMISSIONS.stream()
                .anyMatch(code -> permissionService.hasPermission(user, code, scope));
    }

    private static void requireActionReason(String reason) {
        if (!StringUtils.hasText(reason) || reason.trim().length() < 3) {
            throw new IllegalArgumentException("reason is required");
        }
    }

    private void audit(CurrentUser user, BlacklistRecord record, String action, String reason) {
        auditService.record(new AuditCommand(
                user.ikalCompanyId(),
                null,
                record.getScopeType() == ScopeType.BRAND ? record.getScopeId() : null,
                user.userId(),
                action,
                "BLACKLIST_RECORD",
                record.getId(),
                reason == null ? null : "{\"reasonPresent\":true}"));
    }
}
