# Arabic/English Local Projection Parity — 2026-08-02

Target: `http://127.0.0.1:8080`, backend dev profile  
Command: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/i18n/Test-LocalizedProjectionParity.ps1`

The comparison uses separate Arabic and English requests against the same running seeded database.
Localized display strings are allowed to differ. Response property shape, publication timestamps,
content block identity/order, brand codes and qualifiers, job IDs/types, and legal versions must be
identical.

Verified projections:

- five published pages: Home, About, Services, Contact, and FAQ;
- six active brands using the same brand codes in both locales;
- five published jobs using the same IDs in both locales;
- Privacy Policy and Applicant Privacy Notice using the same types and versions; and
- `meta.locale`/`meta.direction` equal to `ar`/`RTL` and `en`/`LTR` respectively.

Result: **Pass**. This is local-development parity evidence, not content-quality, legal-approval, or
production-readiness evidence.
