package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.CustomerComment;
import com.ikal.ops.customer.dto.CreateCustomerCommentCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CustomerCommentService {
    CustomerComment create(CreateCustomerCommentCommand command, CurrentUser user);

    CustomerComment approve(UUID commentId, CurrentUser user);

    CustomerComment reject(UUID commentId, CurrentUser user);

    CustomerComment hide(UUID commentId, CurrentUser user);
}
