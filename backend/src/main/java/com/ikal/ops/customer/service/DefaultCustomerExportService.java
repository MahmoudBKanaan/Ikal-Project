package com.ikal.ops.customer.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerExportResult;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerExportService implements CustomerExportService {
    private static final String DATASET = "CUSTOMERS";
    private static final String HEADER = "id,full_name,phone,email,status,created_at\r\n";
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter
            .ofPattern("yyyyMMdd-HHmmss")
            .withZone(ZoneOffset.UTC);

    private final CustomerRepository customerRepository;
    private final CustomerManagementPermissionPolicy permissionPolicy;
    private final AuditService auditService;

    public DefaultCustomerExportService(
            CustomerRepository customerRepository,
            CustomerManagementPermissionPolicy permissionPolicy,
            AuditService auditService) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.permissionPolicy = Objects.requireNonNull(
                permissionPolicy, "permissionPolicy is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    @Override
    @Transactional
    public CustomerExportResult exportCsv(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        permissionPolicy.requireExport(user);
        boolean includeSensitive = permissionPolicy.canReadSensitive(user);
        List<Customer> customers = customerRepository
                .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(
                        user.ikalCompanyId());
        StringBuilder csv = new StringBuilder(HEADER);
        customers.forEach(customer -> append(csv, customer, includeSensitive));
        UUID exportId = UUID.randomUUID();
        auditService.recordBulkExport(
                user.ikalCompanyId(), null, null, user.userId(), exportId,
                DATASET, "CSV", customers.size());
        return new CustomerExportResult(
                exportId,
                "customers-" + FILE_TIME.format(Instant.now()) + ".csv",
                csv.toString().getBytes(StandardCharsets.UTF_8),
                customers.size());
    }

    private static void append(
            StringBuilder csv, Customer customer, boolean includeSensitive) {
        csv.append(cell(customer.getId()))
                .append(',').append(cell(customer.getFullName()))
                .append(',').append(cell(includeSensitive
                        ? customer.getPhone() : CustomerPhoneMasker.mask(customer.getPhone())))
                .append(',').append(cell(customer.getEmail()))
                .append(',').append(cell(customer.getStatus()))
                .append(',').append(cell(customer.getCreatedAt()))
                .append("\r\n");
    }

    private static String cell(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }
}
