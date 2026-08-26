package com.ikal.ops.customer.service;

public final class CustomerEmailMasker {
  private CustomerEmailMasker() {}

  public static String mask(String email) {
    if (email == null || email.isBlank()) return null;
    String value = email.trim();
    int separator = value.indexOf('@');
    if (separator <= 0 || separator == value.length() - 1) return "***";
    String local = value.substring(0, separator);
    String visible =
        local.codePointCount(0, local.length()) == 1
            ? local
            : local.substring(0, local.offsetByCodePoints(0, 1));
    return visible + "***@" + value.substring(separator + 1);
  }
}
