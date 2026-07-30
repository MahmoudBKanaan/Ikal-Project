# Staging Checklist

Use this checklist for every release candidate before production promotion. Staging is
production-like validation, not a source of operational truth. SKB v3 requires no
unmasked production personal data, completed smoke and security tests, and documented
manual validation before production.

Checking an item means its evidence has been reviewed for this exact artifact. Write
`N/A` only with a reason and approver. A previous release result is not current
evidence.

## Release record

| Field | Value |
| --- | --- |
| Release/version | |
| Source commit | |
| Artifact/image digest | |
| CI run/evidence URL | |
| Staging deployment ID | |
| Flyway version before/after | |
| Change/release ticket | |
| Release owner | |
| Validator(s) | |
| Deployment time (UTC) | |
| Observation window | |
| Production target window | |

## 1. Candidate and change review

- [ ] The candidate was built by the approved CI workflow from the recorded commit.
- [ ] Unit, integration, migration, startup, security, formatting, dependency, image,
      and required test-report gates completed successfully.
- [ ] The immutable digest—not only a mutable tag—matches the deployed candidate.
- [ ] The release scope, affected modules, external contracts, and operational impact
      have been reviewed.
- [ ] New/changed permissions, scopes, audit events, data fields, endpoints, jobs,
      integrations, and feature flags are identified.
- [ ] Vulnerability findings are resolved or have an approved, expiring risk record and
      compensating controls.
- [ ] The release contains no source secrets, production values, private keys, tokens,
      generated personal-data fixtures, or committed `.env` files.

Evidence/notes:

```text

```

## 2. Staging data and environment isolation

- [ ] `SPRING_PROFILES_ACTIVE=staging` is the only active environment profile.
- [ ] Database, Redis, object-storage bucket, OIDC client, CAPTCHA, provider accounts,
      encryption keys, and integration credentials are staging-specific.
- [ ] Staging cannot route writes, callbacks, notifications, payments, or orders to
      production systems or real customers.
- [ ] No unmasked production customer, applicant, employee, payment, document, contact,
      complaint, or audit data is present.
- [ ] Test accounts and fixtures are synthetic, identifiable, scoped, and disposable.
- [ ] Network rules expose only approved ingress and keep database, Redis, storage
      administration, and management paths private.
- [ ] Secrets are injected by the approved secret mechanism and do not appear in logs,
      manifests, command arguments, evidence, or process diagnostics.

Evidence/notes:

```text

```

## 3. Configuration and security baseline

- [ ] HTTPS and trusted forwarded-header behavior are correct for staging ingress.
- [ ] CORS contains exact approved staging origins and no unsafe wildcard/credential
      combination.
- [ ] OIDC issuer, audience, expiry, not-before, disabled-user, permission, and scope
      enforcement use staging identities.
- [ ] Cookie sessions, if enabled, enforce Secure/HttpOnly/SameSite and CSRF policy.
- [ ] Public API rate limits and CAPTCHA/Turnstile hooks fail closed as configured.
- [ ] Safe error responses hide stack traces, SQL details, token contents, secrets, and
      sensitive provider information.
- [ ] OpenAPI, Swagger, actuator, and diagnostic exposure matches the approved staging
      policy; sensitive actuator endpoints are not exposed.
- [ ] Object storage is private and sensitive downloads require permission, scope,
      ownership where applicable, and audit.
- [ ] Payment/client state, webhook signature, external inbox deduplication, and raw
      payload permissions retain their server-side trust boundaries.

Evidence/notes:

```text

```

## 4. Database and Flyway

- [ ] All migration files are reviewed, versioned, forward-only, and unchanged after
      prior application.
- [ ] `flyway validate` succeeds against the candidate migration set.
- [ ] The staging migration uses the same controlled mechanism planned for production;
      application replicas do not race migration execution.
- [ ] Migration duration, locks, disk impact, backfill, and index/constraint behavior
      have been observed with representative data volume.
- [ ] Row counts and critical invariants are recorded before and after data migrations.
- [ ] Expand–migrate–contract compatibility has been verified across old/new
      application and worker versions where rolling deployment requires it.
- [ ] Append-only audit/history data, UUID identity, foreign keys, monetary precision,
      timestamps, and bilingual columns remain intact.
- [ ] Production backup/recovery requirements and the forward-fix plan are documented.
- [ ] No `flyway clean`, destructive reset, manual schema edit, or altered Flyway
      history was used to make staging pass.

Evidence/notes:

```text

```

## 5. Startup, probes, and dependencies

- [ ] Every new instance starts with the expected version/digest and staging profile.
- [ ] `/actuator/health/liveness` succeeds without exposing sensitive details.
- [ ] `/actuator/health/readiness` succeeds before traffic registration and accurately
      reflects the ability to serve requests.
- [ ] PostgreSQL and Redis connections use the expected staging endpoints and TLS/auth
      policy.
- [ ] Object storage, OIDC discovery/keys, secret retrieval, CAPTCHA, and all enabled
      provider dependencies behave as expected.
- [ ] A dependency failure does not cause unsafe authorization, payment verification,
      signature verification, secret retrieval, or sensitive file access.
- [ ] Graceful shutdown/draining preserves in-flight requests and does not duplicate
      asynchronous processing.

Evidence/notes:

```text

```

## 6. Required smoke validation

- [ ] Application startup and standard success/failure envelopes are verified.
- [ ] Anonymous public endpoints expose only active/published data and no applicant,
      customer, employee, credential, raw payload, or unnecessary internal data.
- [ ] Customer endpoints enforce authentication and self-access for profiles, orders,
      complaints, files, and notifications.
- [ ] Management endpoints enforce authentication, permission, scope, safe pagination,
      sorting/filtering allowlists, and sensitive-field masking.
- [ ] A representative authorized and denied flow is verified for every module changed
      by this release.
- [ ] Order creation recalculates pricing, validates availability/modifiers, ignores
      client totals, preserves snapshots, and follows the allowed lifecycle.
- [ ] Payment state changes only through trusted PaymentService/provider verification;
      refunds require permission and audit.
- [ ] Complaint, recruitment, HR, content, file, and integration workflows changed by
      this release complete with expected state, access, and audit behavior.
- [ ] Inbox/outbox retry and idempotency behavior is verified for affected asynchronous
      integrations without creating duplicate internal orders or side effects.

Evidence/notes:

```text

```

## 7. Required security validation

- [ ] Unauthenticated, wrong-permission, wrong-scope, wrong-owner, and invalid-state
      requests fail safely for affected protected operations.
- [ ] Cross-company, brand, outlet, kitchen, legal-entity, and customer-object access
      tests applicable to the release show no data leakage.
- [ ] Login/OTP throttling, account risk behavior, token validation, and disabled-user
      rejection are verified when authentication code/configuration changed.
- [ ] Public-form rate limiting, anti-spam validation, and CAPTCHA failure/bypass cases
      are verified when public forms changed.
- [ ] File size, extension, MIME, magic-byte, dangerous content, scan state, filename,
      and sensitive-download authorization are verified when file flows changed.
- [ ] Injection, unsafe sorting/filtering, dangerous markup, control characters, path
      traversal, and mass-assignment cases applicable to changed inputs fail safely.
- [ ] Invalid webhook signatures and client-supplied paid status are rejected.
- [ ] Logs, errors, audit metadata, and traces contain no tokens, OTPs, card data,
      credentials, document contents, or unrestricted personal/provider payloads.
- [ ] Suspicious actions create `SecurityEvent`; legitimate sensitive actions create
      append-only `AuditEvent` through service logic.

Evidence/notes:

```text

```

## 8. Arabic, English, and accessibility-facing behavior

- [ ] `Accept-Language: ar`, regional Arabic, `en`, missing/unsupported language, and
      fallback behavior are verified on affected APIs.
- [ ] Standard envelopes return the resolved locale and `RTL` for Arabic / `LTR` for
      English/default.
- [ ] Public/customer display values resolve by locale with documented fallback;
      management responses retain both Arabic and English fields.
- [ ] Arabic-only, English-only, and mixed input preserves display spelling and uses
      Unicode code-point length/security validation.
- [ ] Arabic search covers changed searchable modules; tatweel, diacritic, letter
      variant, and phone/order numeral normalization affects search keys only.
- [ ] Arabic validation and error messages are meaningful, safe, and fall back to
      English only when Arabic catalogue text is unavailable.
- [ ] Arabic filenames remain safe display metadata and are never used as object keys
      or uncontrolled response headers.

Evidence/notes:

```text

```

## 9. Files, integrations, and external providers

- [ ] Uploaded files remain unavailable until required validation/scan state permits
      access; infected/rejected files cannot be downloaded.
- [ ] Sensitive CV, employee document, legal certificate, and other protected file
      reads are authorized and audited.
- [ ] Staging provider credentials are references to secret-manager entries; no actual
      third-party secret or sensitive payment data is persisted in plaintext.
- [ ] Webhook signature verification uses the original provider bytes and trusted
      provider state; replay/duplicate events remain idempotent.
- [ ] Restricted raw payload access requires its dedicated permission and does not leak
      through normal order/integration responses or logs.
- [ ] Outbox delivery, retry/backoff, terminal failure alerting, and inbox deduplication
      are observable for changed integration points.
- [ ] External notifications/messages are routed only to approved staging sinks or
      synthetic recipients.

Evidence/notes:

```text

```

## 10. Audit, monitoring, and operational readiness

- [ ] Request/correlation IDs propagate through application, worker, audit, and
      integration activity.
- [ ] Audit and security-event writes succeed and append-only database protection is
      intact.
- [ ] Logs, metrics, traces, dashboards, and alert routes identify the candidate
      version and environment without exposing sensitive data.
- [ ] Alerts for authentication abuse, authorization probing, application attacks,
      audit failure, integration retry exhaustion, backup/scan failure, and platform
      health reach the responsible staging/on-call channel.
- [ ] Error rate, latency, resource saturation, database health, queue backlog, and
      critical business indicators remain within the release thresholds for the full
      observation window.
- [ ] Operators can identify the incident commander, release owner, database owner,
      security owner, escalation path, and restricted evidence location.
- [ ] Production configuration, capacity, monitoring thresholds, maintenance window,
      and communication plan are ready and independently reviewed.

Evidence/notes:

```text

```

## 11. Rollback and recovery rehearsal

- [ ] Rollback and forward-fix triggers are measurable and assigned to named operators.
- [ ] The last approved production artifact remains available by immutable digest.
- [ ] Application rollback compatibility with the migrated schema is proven; if not,
      the release is explicitly forward-fix-only with containment steps.
- [ ] Recovery accounts for in-flight requests, provider callbacks, payments, uploads,
      inbox/outbox events, notifications, and partially completed business operations.
- [ ] Backup/restore evidence meets the production change risk and recovery objective.
- [ ] Emergency database access, incident response, and credential rotation procedures
      are available to authorized operators.
- [ ] A failed or aborted staging deployment was reset through an approved recovery
      path—not by hiding migration or data-integrity failures.

Evidence/notes:

```text

```

## 12. Promotion decision

Promotion is blocked if any required item is incomplete, evidence is missing, the
artifact differs from the candidate, unmasked production data was used, a security or
data-integrity issue remains unresolved, audit/monitoring is unavailable, or rollback/
forward recovery is not credible.

| Decision | Name | Date/time (UTC) | Evidence/comment |
| --- | --- | --- | --- |
| Release owner: approve / reject | | | |
| Technical validator: approve / reject | | | |
| Security validator: approve / reject | | | |
| Database/migration validator: approve / reject | | | |
| Business/manual validator: approve / reject | | | |
| Production approver: approve / reject | | | |

Final decision: **APPROVED / REJECTED**

Approved production artifact digest:

```text

```

Open risks, exceptions, owners, and expiry dates:

```text

```

## References

- [Deployment](DEPLOYMENT.md)
- [Security Operations](../security/SECURITY_OPERATIONS.md)
- [Migration Policy](../database/MIGRATION_POLICY.md)
- [API Standards](../api/API_STANDARDS.md)
- [Arabic Support](../i18n/ARABIC_SUPPORT.md)
- [File Upload Security](../security/FILE_UPLOAD_SECURITY.md)
- [Audit Logging](../security/AUDIT_LOGGING.md)

