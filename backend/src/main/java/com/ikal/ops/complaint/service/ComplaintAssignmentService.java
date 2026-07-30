package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ComplaintAssignmentService {
    Complaint assign(UUID complaintId, UUID assigneeUserId, CurrentUser user);

    Complaint unassign(UUID complaintId, CurrentUser user);
}
