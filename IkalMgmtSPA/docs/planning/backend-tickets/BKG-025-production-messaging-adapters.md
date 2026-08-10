# BKG-025 — Production messaging and notification adapters

Priority: P0  
Status: BLOCKED  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: Security/privacy lead (person unassigned)  
Affected frontend: Authentication, recruitment, complaints  
Decision: [ADR-044](../../decisions/ADR-044-bkg-021-026-platform-contract-boundaries.md)

## Blocking authority

P0D-018 has not approved WhatsApp, SMS, email, or notification providers.
Provider-neutral gateway interfaces and request models are integration boundaries,
not proof of active production delivery.

## Closure evidence required

- approved providers, sender identities, templates, consent/privacy, data residency,
  credentials ownership, cost/rate limits, and incident policy;
- OTP-specific expiry, attempt, anti-enumeration, rate-limit, and delivery semantics;
- recruitment/complaint notification rules and authoritative delivery outcomes;
- retry/deduplication, webhook authenticity, monitoring, alerting, and safe errors;
- staging delivery evidence, frozen OpenAPI, security/privacy review, and named
  approval.

The application must fail safely and must not report placeholder delivery as sent.
