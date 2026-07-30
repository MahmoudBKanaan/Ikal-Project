# Dependency security and license exceptions

Production dependencies must pass `pnpm dependency:audit` at high severity and
`pnpm dependency:licenses`. CI runs both checks. An exception never consists solely of
suppressing a scanner result.

An exception requires the dependency and exact version, advisory or license, affected
surface, exploitability assessment, compensating controls, accountable owner,
independent security/legal reviewer as applicable, approval date, and an expiry date.
It must link to a tracked remediation item. Expired exceptions fail the gate.

License exceptions are recorded in `config/license-exceptions.json` using an exact
`name@version` value and `expiresOn`; approval evidence remains in the linked review
record. Vulnerability exceptions must use the package manager's supported
version-specific audit configuration only after the same review. Broad severity
suppression is prohibited.
