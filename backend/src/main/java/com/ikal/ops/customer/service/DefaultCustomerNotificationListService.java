package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.notification.dto.CustomerNotificationSummary;
import com.ikal.ops.notification.repository.NotificationRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerNotificationListService implements CustomerNotificationListService {
    private final NotificationRepository notificationRepository;

    public DefaultCustomerNotificationListService(NotificationRepository notificationRepository) {
        this.notificationRepository = Objects.requireNonNull(
                notificationRepository, "notificationRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerNotificationSummary> list(
            PaginationRequest pagination, CurrentUser user) {
        Objects.requireNonNull(pagination, "pagination is required");
        Objects.requireNonNull(user, "user is required");
        return PageResponse.from(
                notificationRepository
                        .findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDescIdDesc(
                                user.userId(), pagination.toPageable()),
                CustomerNotificationSummary::from);
    }
}
