package com.ikal.ops.customer.service;

/** Controlled rejection for repeated rating submissions against the same order target. */
public class DuplicateCustomerRatingException extends IllegalStateException {
    public DuplicateCustomerRatingException() {
        super("customer rating already exists for order target");
    }
}
