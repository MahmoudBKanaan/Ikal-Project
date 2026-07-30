package com.ikal.ops.complaint.dto;

public record CreateComplaintReplyCommand(String body, boolean customerVisible) {
}
