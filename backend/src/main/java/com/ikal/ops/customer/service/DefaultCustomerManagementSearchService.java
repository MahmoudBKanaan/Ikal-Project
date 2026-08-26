package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.api.SortAllowlist;
import com.ikal.ops.common.api.SortDirection;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.CustomerSummary;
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
  private static final SortAllowlist SORT =
      SortAllowlist.builder()
          .allow("createdAt")
          .allow("fullName")
          .allow("status")
          .defaultSort("createdAt", SortDirection.DESC)
          .build();
  private final CustomerRepository customerRepository;
  private final CustomerManagementPermissionPolicy permissionPolicy;
  private final PhoneOrderNumberNormalizationService numberNormalization;

  public DefaultCustomerManagementSearchService(
      CustomerRepository customerRepository,
      CustomerManagementPermissionPolicy permissionPolicy,
      PhoneOrderNumberNormalizationService numberNormalization) {
    this.customerRepository =
        Objects.requireNonNull(customerRepository, "customerRepository is required");
    this.permissionPolicy =
        Objects.requireNonNull(permissionPolicy, "permissionPolicy is required");
    this.numberNormalization =
        Objects.requireNonNull(numberNormalization, "numberNormalization is required");
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<CustomerSummary> search(
      String query,
      CustomerStatus status,
      PaginationRequest pagination,
      String sortBy,
      String sortDirection,
      CurrentUser user) {
    Objects.requireNonNull(user, "user is required");
    Objects.requireNonNull(pagination, "pagination is required");
    permissionPolicy.requireRead(user);
    String rawQuery = StringUtils.hasText(query) ? query.trim() : null;
    String normalizedTextQuery =
        rawQuery == null ? null : ArabicSearchNormalizer.normalizeForSearch(rawQuery);
    String normalizedPhoneQuery =
        rawQuery == null ? null : numberNormalization.normalizePhone(rawQuery);
    if (normalizedPhoneQuery != null && normalizedPhoneQuery.isEmpty()) {
      normalizedPhoneQuery = null;
    }
    org.springframework.data.domain.Sort stableSort =
        SORT.toSpringSort(sortBy, sortDirection)
            .and(org.springframework.data.domain.Sort.by("id").ascending());
    Page<CustomerSummary> result =
        customerRepository
            .searchManagementCustomersNormalized(
                user.ikalCompanyId(),
                status,
                normalizedTextQuery,
                normalizedPhoneQuery,
                rawQuery,
                pagination.toPageable(stableSort))
            .map(CustomerSummary::from);
    return PageResponse.from(result);
  }
}
