package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.dto.ManagementComplaintSummary;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ManagementComplaintDetailService {
    ManagementComplaintSummary get(UUID complaintId, CurrentUser user);
}
