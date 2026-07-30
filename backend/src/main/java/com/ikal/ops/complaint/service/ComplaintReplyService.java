package com.ikal.ops.complaint.service;

import com.ikal.ops.complaint.domain.ComplaintReply;
import com.ikal.ops.complaint.dto.CreateComplaintReplyCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface ComplaintReplyService {
    ComplaintReply reply(UUID complaintId, CreateComplaintReplyCommand command, CurrentUser user);
}
