package com.ikal.ops.customer.dto;

/** Public-safe moderated comment projection; excludes customer and internal target identifiers. */
public record PublicCustomerCommentResponse(String body) {
}
