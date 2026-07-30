# IFM Security Policy

## Reporting

Do not open a public issue containing a vulnerability, personal data, credentials,
tokens, signed URLs, provider payloads, or exploitation details. Use the Ikal private
security reporting channel after P0D-016 defines and approves it. Until then, report
privately to the accountable project owner.

## Non-negotiable controls

- The backend authorizes every protected read and mutation.
- Frontend role checks and feature flags never grant access.
- Secrets never enter this repository or a `VITE_*` variable.
- Sensitive HR, applicant, customer, audit, and security data is not persisted in
  browser storage or telemetry.
- Tokens, cookies, OTPs, credentials, CV/document contents, signed URLs, payment data,
  and raw sensitive payloads are never logged.
- Dependencies and production artifacts must pass the documented CI and launch gates.

Do not include sensitive reproduction data in screenshots, test fixtures, analytics,
error reports, or support bundles.
