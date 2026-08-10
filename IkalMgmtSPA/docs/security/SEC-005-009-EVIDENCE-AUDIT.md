# SEC-005–009 Evidence Audit

Date: 2026-07-30  
Accountable role: Security lead (person unassigned)  
Reviewer role: Independent security reviewer (person unassigned)  
Execution constraint: No tests, builds, dependency audits, scanners, or deployments
were run at the user's direction.

| Task    | Status  | Evidence                                                                                                                                                                                       | Missing completion evidence                                                                                                                                                                                   |
| ------- | ------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| SEC-005 | PARTIAL | React text rendering is used; no arbitrary HTML injection was found; structured details avoid markup execution; fixed observability allowlists and security lint tooling exist                 | Approved external-link/URL component policy, comprehensive DOM sink review, runtime CSP/browser validation, dependency review results and malicious-input evidence                                            |
| SEC-006 | PARTIAL | Return paths are restricted to the current origin; internal links use relative paths; preview capabilities fail closed                                                                         | Approved upload/download/provider origins and schemes, one reusable validator applied to upload/download/external/preview URLs, redirect inventory, backend signed-URL validation and executed negative cases |
| SEC-007 | PARTIAL | Vite now disables source maps for `production` mode                                                                                                                                            | Production build/artifact inspection, hosting/CDN check, monitoring upload policy if maps are later required, access controls, retention and named approval                                                   |
| SEC-008 | PARTIAL | Runtime/package-manager versions and dependencies are pinned; lockfile exists; audit and license scripts exist; emergency procedure is documented                                              | CI workflow and lockfile-drift enforcement, automated results/retention, dependency update automation, SBOM/provenance/integrity evidence, approved exception process and exercised emergency procedure       |
| SEC-009 | PARTIAL | Runtime dependency set is small; production browser SDKs are not currently declared; [third-party register](THIRD_PARTY_DATA_FLOW_REGISTER.md) records current libraries and blocked providers | Named privacy/security review, production bundle/network inventory, provider/SDK approvals, CSP/SRI assessment, complete vendor data flows, kill switches and periodic review evidence                        |

## SEC-006 URL classes

| URL class                  | Fail-closed rule                                                                                                      |
| -------------------------- | --------------------------------------------------------------------------------------------------------------------- |
| Login return/redirect      | Same-origin internal absolute path only; reject credentials, protocol-relative URLs, backslashes and external origins |
| Protected preview          | Dedicated backend-issued contract; approved HTTPS origin/path/audience/expiry only; never anonymous draft access      |
| Direct upload              | HTTPS only and exact backend-approved storage origin; short-lived grant; no ambient application credentials sent      |
| Signed download            | HTTPS only and exact backend-approved delivery origin; request on demand; no persistence/log/referrer leakage         |
| External help/support link | Approved HTTPS origin; visible destination; safe `noopener noreferrer` behavior for a new context                     |

Provider-origin values remain unassigned until P0D-016/P0D-018 approve them.
