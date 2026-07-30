package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.CreateCustomerComplaintCommand;
import com.ikal.ops.security.CurrentUser;

public interface CustomerComplaintCreationService {
    Complaint create(CreateCustomerComplaintCommand command, CurrentUser user);
}
