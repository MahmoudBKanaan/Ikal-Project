# Privacy-safe IFM support procedure

Support may request:

- environment and visible frontend release;
- approximate time and safe screen/action name;
- validated request ID or correlation ID shown by the application;
- user-visible localized error code/message;
- affected scope label only when necessary and authorized.

Support must never request passwords, OTPs, access/refresh tokens, cookies, signed
URLs, CVs, complaint text, employee/applicant/customer records, bank details, full
addresses, raw API payloads, browser storage dumps, unrestricted HAR files, or
screenshots containing unnecessary PII.

The support agent searches backend-controlled logs using the safe ID and time window,
records only the minimum incident reference, and escalates suspected security/privacy
events through the approved incident channel. Frontend support trails are bounded,
in-memory diagnostics and never replace backend audit records.

If an image or network capture is essential, security/privacy must approve its exact
scope and redaction before collection. Credentials are never accepted even if the user
volunteers them.
