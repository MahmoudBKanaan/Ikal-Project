package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.CloseComplaintCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ComplaintCloseService {
    Complaint close(UUID complaintId, CloseComplaintCommand command, CurrentUser user);
}
