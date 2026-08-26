package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.dto.CustomerComplaintDetail;
import com.ikal.ops.complaint.dto.CustomerComplaintMessage;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface CustomerComplaintDetailService {
    CustomerComplaintDetail get(UUID complaintId, CurrentUser user);

    List<CustomerComplaintMessage> messages(UUID complaintId, CurrentUser user);
}
