# Observability privacy review register

P0D-015 is the approval authority. Until it is approved, production analytics and every
third-party monitoring SDK remain disabled. Adding an event or SDK requires updating
this register, security/privacy approval, data-flow review, retention/region review and
tests proving the emitted shape.

## Prohibited data

Passwords, OTPs, access/refresh/reset tokens, cookies, authorization headers, signed
URLs, addresses, complaint or free-text content, CV contents, employee/applicant/customer
data, payment data, filenames, raw payloads, and sensitive or internal database IDs are
forbidden in metrics, analytics, logs, monitoring events and breadcrumbs.

## Event review

| Event family                                        | Purpose                          | Allowed data                                                                      | PII/secret review                                          | Production status                       |
| --------------------------------------------------- | -------------------------------- | --------------------------------------------------------------------------------- | ---------------------------------------------------------- | --------------------------------------- |
| Six operational metrics in `OPERATIONAL_METRICS.md` | Availability/performance         | Fixed name, numeric value/unit, outcome/status class, environment/release         | Allowlist contains no free text or identifiers             | Disabled pending P0D-015                |
| `frontend-error`                                    | Failure rate/support correlation | Failure kind/status class, environment/release, validated request/correlation IDs | Raw error/message/stack/payload/URL excluded structurally  | Disabled pending P0D-015/P0D-016        |
| Safe breadcrumbs                                    | Diagnostic sequence              | Fixed event/outcome and validated request/correlation IDs                         | No metadata/message/URL/payload field exists               | Disabled pending P0D-015                |
| Frontend support trail                              | Short-lived support linkage      | Environment/release/time and validated request/correlation IDs                    | Memory-only, bounded, cleared on logout; not backend audit | Internal-only; no external transmission |

## Third-party SDK review

| SDK/provider    | Data sent    | Retention/region | Consent/legal basis | Decision                          |
| --------------- | ------------ | ---------------- | ------------------- | --------------------------------- |
| None installed  | None         | Not applicable   | Not applicable      | Approved default                  |
| Future provider | Not approved | Not approved     | Not approved        | Prohibited until P0D-015 approval |
