# LOCAL-DEV-BASELINE-001: Current Local Development Action Baseline

- Status: Adopted / Frozen
- Recorded date: 2026-08-01
- Change control: Changes require an approved ADR.
- Related decision: `../decisions/ADR-001-LOCAL-DEV-TARGET.md`

This record defines the current meanings of A-001 through A-012. Identically numbered annotations in older records are historical references.

## A-001 - Adopt the Public SPA Knowledge Base

The Public SPA Knowledge Base is adopted as the product, route, backend-authority, privacy, and accessibility baseline. Exact release DTOs and operation IDs still come from the applicable approved OpenAPI contract; the frontend must not invent missing backend authority.

## A-002 - Current completion target

The previous production-completion target is replaced for the current implementation phase by **Local Dev Operationality**. Production release governance remains separate and cannot be inferred from local completion.

## A-003 - Local operationality definition

Local Dev Operational means a clean workstation can use documented commands to run:

1. The backend in its development profile.
2. Every required local backend dependency.
3. The Public SPA configured against real local backend APIs.

Mock-only route behavior does not satisfy this gate.

## A-004 - Anonymous Public SPA

The Public SPA remains anonymous. It does not register or expose:

- Applicant Login/Register (PUB-10).
- Applicant Profile (PUB-11).
- Application Status (PUB-12).

Direct requests use the generic public-safe not-found behavior and must not reveal future applicant functionality.

## A-005 - Explicit MVP exclusions

The SPA MVP excludes:

- Home offers, coupons, and offer logic.
- Public reviews, ratings, and comments.
- Loyalty and wallet functionality.
- Food ordering, checkout, and payment.
- Management or employee functions and anonymous CMS previews.

## A-006 - Local system boundary

The local system boundary contains:

| Component | Boundary responsibility |
|---|---|
| Backend | Runs the development profile and owns public contracts, business rules, publication state, submissions, and private-file workflow |
| Database | Stores fake/resettable development content and transactional state required by the backend profile |
| Required local infrastructure | Only services required by that development profile, including development-only anti-abuse, private object storage, and scanner substitutes/adapters where applicable |
| Public SPA | Anonymous browser client using approved real local public APIs |
| IFM | Included only when needed to create, edit, approve, or publish content consumed by the SPA; it is not part of the public browser surface |

Third-party production services, production credentials, production data, and production activation are outside the local completion boundary.

## A-007 - Local data rule

Local development uses fake, deterministic, or resettable data only. It must not contain copied production:

- PII or applicant/contact records.
- CVs, uploaded files, messages, databases, or backups.
- Secrets, passwords, private keys, API tokens, signed URLs, or session artifacts.
- CAPTCHA, storage, scanner, analytics, email, messaging, or other provider credentials.

Development adapters and credentials must be local-only, non-production, replaceable, documented safely, and excluded from source control when secret-bearing. Reset commands must return the environment to a known fake-data state.

## A-008 - Local write rule

Contact and Job Application may run end to end through explicit development adapters, test modes, or emulators for anti-abuse, private object storage, file scanning, messaging, and related provider behavior. These mechanisms must:

- Be visibly development-only and selected by the backend development profile.
- Preserve the real local public API boundary and representative success/failure/retry/replay behavior.
- Use fake/resettable data and non-production files.
- Fail safely when misconfigured.
- Never imply provider certification, security accreditation, legal approval, capacity validation, or production readiness.

## A-009 - Local design rule

The SPA implements the **Ikal Heritage Premium** theme through Material 3 methods:

- Warm, brand-aligned tonal surfaces.
- Deliberate elevation and restrained depth.
- Accessible interaction state layers.
- Positive semantic colors for success, information, caution, and error states while preserving accessible contrast.
- Business-oriented icons suited to corporate, brand, service, contact, recruitment, legal, and help contexts.

Material 3 is the component and interaction methodology; it does not replace the adopted Ikal olive, gold, ivory, sand, charcoal, Arabic-first direction, or premium Abha/Saudi-rooted character.

## A-010 - Local evidence rule

Every local-completion claim must be reproducible from a clean clone using the documented local runbook. Evidence must identify:

- Repository revision.
- Prerequisites and versions.
- Configuration/bootstrap command.
- Infrastructure/backend/SPA start commands.
- Seed/reset commands.
- Automated test and verification commands.
- Expected ports, health checks, and observable results.

Undocumented workstation state, manual database edits, private files, or unrecorded credentials invalidate the claim.

## A-011 - Local-only decision log

Unresolved or provisional development-profile assumptions are recorded in `../decisions/LOCAL_ONLY_DECISION_LOG.md`, including ports, adapters, seed data, local dependencies, and feature switches. Local decisions cannot authorize production behavior and must be revisited before any production phase.

## A-012 - Intentional production exclusions

The Local Dev Operational checklist intentionally excludes:

- Production deployment and infrastructure certification.
- Final legal/content approval.
- Real production CAPTCHA, storage, scanner, email, messaging, analytics, or other providers.
- WAF and production edge-security configuration.
- Production monitoring, alerting, and operational support readiness.
- Production domains, DNS, TLS certificates, and public routing.
- Production rollback execution/readiness.
- Go-live or production-activation approval.

No local completion statement may be represented as evidence that these production concerns pass.
