package com.ikal.ops.security.service;

/** Creates the external identity that authenticates a Management SPA user. */
public interface ManagementIdentityProvisioner {

    ProvisionedIdentity provision(String email, String displayName, String temporaryPassword);

    void deprovision(String subject);

    record ProvisionedIdentity(String subject) {
        public ProvisionedIdentity {
            if (subject == null || subject.isBlank()) {
                throw new IllegalArgumentException("subject is required");
            }
            subject = subject.trim();
        }
    }
}
