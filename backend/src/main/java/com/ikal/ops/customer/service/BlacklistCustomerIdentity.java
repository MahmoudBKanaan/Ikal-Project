package com.ikal.ops.customer.service;

/** Human-readable customer identity exposed on authorized blacklist management views. */
public record BlacklistCustomerIdentity(String name, String email) {}
