package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.ResolveComplaintCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ComplaintResolutionService {
    Complaint resolve(UUID complaintId, ResolveComplaintCommand command, CurrentUser user);
}
