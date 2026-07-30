package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultCustomerManagementSearchService implements CustomerManagementSearchService {
    private final CustomerRepository customerRepository;
    private final CustomerManagementPermissionPolicy permissionPolicy;
    private final PhoneOrderNumberNormalizationService numberNormalization;

    public DefaultCustomerManagementSearchService(
            CustomerRepository customerRepository,
            CustomerManagementPermissionPolicy permissionPolicy,
            PhoneOrderNumberNormalizationService numberNormalization) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.permissionPolicy = Objects.requireNonNull(
                permissionPolicy, "permissionPolicy is required");
        this.numberNormalization = Objects.requireNonNull(
                numberNormalization, "numberNormalization is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ManagementCustomerSummary> search(
            String query,
            CustomerStatus status,
            PaginationRequest pagination,
            CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Objects.requireNonNull(pagination, "pagination is required");
        permissionPolicy.requireRead(user);
        boolean includeSensitive = permissionPolicy.canReadSensitive(user);
        String rawQuery = StringUtils.hasText(query) ? query.trim() : null;
        String normalizedTextQuery = rawQuery == null
                ? null : ArabicSearchNormalizer.normalizeForSearch(rawQuery);
        String normalizedPhoneQuery = rawQuery == null
                ? null : numberNormalization.normalizePhone(rawQuery);
        if (normalizedPhoneQuery != null && normalizedPhoneQuery.isEmpty()) {
            normalizedPhoneQuery = null;
        }
        Page<ManagementCustomerSummary> result = customerRepository.searchManagementCustomersNormalized(
                        user.ikalCompanyId(), status, normalizedTextQuery,
                        normalizedPhoneQuery, rawQuery, pagination.toPageable())
                .map(customer -> ManagementCustomerSummary.from(customer, includeSensitive));
        return PageResponse.from(result);
    }
}
