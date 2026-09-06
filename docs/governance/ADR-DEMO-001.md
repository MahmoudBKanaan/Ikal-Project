# ADR-DEMO-001: isolated low-memory, local-auth demonstration runtime

Date: 2026-09-06. Status: accepted for the user-requested demonstration profile only.

## Context

The owner explicitly requested a low-RAM demo across backend, web/mobile frontends and
Docker, without simulators or Keycloak, using existing local authentication and a populated
dataset. This is a separate runtime target, not a redefinition of the KB local-development
baseline or a replacement for production OIDC. `Knowledge Base.txt` is unchanged.

## Decision

Use the existing backend local password/session mechanisms and live domain services.
Management uses HttpOnly cookies plus CSRF; mobile uses signed Local access tokens.
The demo JWT decoder fails closed rather than querying an absent identity provider.
The profile rejects mixed Spring profiles. Frontend local-password mode is accepted only
when its application environment is demo, and checks the backend's advertised auth mode.
The public runtime configuration adds the optional `authenticationMode` string. Its
component was synchronized from the live demo Springdoc schema and management types
regenerated. The remaining canonical OpenAPI paths are preserved; a demo-only document
must not replace the ecosystem snapshot and remove development endpoints.

Keep PostgreSQL, Redis (required for fail-closed login throttling), and private MinIO
storage. Serve both compiled SPAs from one Nginx process. Bound memory, connections and
threads. Do not start external service simulators or dev servers. Use isolated compose
names, ports, database, storage volumes, build directories and mobile application IDs.

Reuse current catalogue/portfolio fixtures and add two explicit local logins plus real
operational aggregates. SQL guards target only `ikal_ops_demo`; a completion marker is
written after all seed stages succeed. Restarts do not reset passwords or user edits.

## Consequences and retained boundaries

Scope, ownership, server pricing, immutable ledger and maker/checker checks remain real.
No external operation is silently converted to successful delivery. The tax simulator is
not advertised; push delivery is explicitly disabled. Arbitrary files are not marked clean
without a scanner. The included sample text is trusted bundled content in private storage.

Demo credentials, no external MFA and loopback HTTP are appropriate only for synthetic,
local demonstrations. LAN exposure requires an explicit private address. This profile must
not be deployed publicly. Provider-dependent limitations and the pre-existing customer
order retry limitation are recorded in the [demo runbook](../operations/DEMO_RUNBOOK.md).

## Verification

Build/type checks and targeted auth tests, fresh Flyway/seed startup, browser tests in both
locales, domain reads, private download, CSRF enforcement and customer cash ordering are
the acceptance checks. Full production certification and provider delivery are not implied.
