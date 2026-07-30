package com.ikal.ops.customer.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.BlacklistRecordRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultBlacklistManagementService implements BlacklistManagementService {
    private final CustomerRepository customerRepository;
    private final BlacklistRecordRepository blacklistRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public DefaultBlacklistManagementService(
            CustomerRepository customerRepository,
            BlacklistRecordRepository blacklistRepository,
            PermissionService permissionService,
            AuditService auditService) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.blacklistRepository = Objects.requireNonNull(
                blacklistRepository, "blacklistRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    @Override
    @Transactional
    public BlacklistRecord create(UUID customerId, String reason, CurrentUser user) {
        requireManage(user);
        Customer customer = customerRepository.findForUpdateById(
                        Objects.requireNonNull(customerId, "customerId is required"))
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (blacklistRepository.existsByCustomerIdAndStatusAndDeletedAtIsNull(
                customer.getId(), BlacklistStatus.ACTIVE)) {
            throw new IllegalStateException("customer already has an active blacklist record");
        }
        BlacklistRecord record = blacklistRepository.saveAndFlush(
                new BlacklistRecord(customer.getId(), reason, user.userId()));
        audit(user, record, "customer.blacklist.created");
        return record;
    }

    @Override
    @Transactional
    public BlacklistRecord lift(UUID recordId, CurrentUser user) {
        requireManage(user);
        BlacklistRecord record = blacklistRepository.findByIdAndDeletedAtIsNull(
                        Objects.requireNonNull(recordId, "recordId is required"))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("blacklistRecord"));
        Customer customer = customerRepository.findForUpdateById(record.getCustomerId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("blacklistRecord"));
        if (!record.belongsToCustomer(customer.getId())) {
            throw NotFoundOrAccessDeniedException.forResource("blacklistRecord");
        }
        record.lift(user.userId());
        BlacklistRecord saved = blacklistRepository.save(record);
        audit(user, saved, "customer.blacklist.lifted");
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlacklistRecord> list(UUID customerId, CurrentUser user) {
        requireManage(user);
        Customer customer = customerRepository.findByIdAndDeletedAtIsNull(
                        Objects.requireNonNull(customerId, "customerId is required"))
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        return blacklistRepository.findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                customer.getId());
    }

    private void requireManage(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        permissionService.require(user, "customer.manage",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private void audit(CurrentUser user, BlacklistRecord record, String action) {
        auditService.record(AuditCommand.of(
                user.ikalCompanyId(), null, user.userId(), action,
                "BLACKLIST_RECORD", record.getId()));
    }
}
