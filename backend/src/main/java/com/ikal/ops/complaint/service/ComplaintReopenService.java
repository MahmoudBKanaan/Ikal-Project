package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.ReopenComplaintCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ComplaintReopenService {
    Complaint reopen(UUID complaintId, ReopenComplaintCommand command, CurrentUser user);
}
