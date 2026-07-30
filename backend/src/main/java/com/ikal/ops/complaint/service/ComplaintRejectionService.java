package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.RejectComplaintCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ComplaintRejectionService {
    Complaint reject(UUID complaintId, RejectComplaintCommand command, CurrentUser user);
}
