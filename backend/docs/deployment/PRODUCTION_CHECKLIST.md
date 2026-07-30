# Production Checklist

Use this checklist for every production deployment. It implements the SKB v3
production rules: manual approval, verified backups, audit logging, monitoring,
secret-manager configuration, disabled debug exposure, safe errors, and no direct
database edits outside the approved emergency process.

Checking an item means current evidence for this exact release has been reviewed.
Marking an item `N/A` requires a reason and approver. A successful staging deployment
is required but does not itself authorize production deployment.

## Release record

| Field | Value |
| --- | --- |
| Release/version | |
| Source commit | |
| Immutable artifact/image digest | |
| CI run/evidence URL | |
| Approved staging deployment/checklist | |
| Production change/release ticket | |
| Flyway version before/after | |
| Release owner | |
| Deployment operator(s) | |
| Incident commander/on-call | |
| Maintenance window (UTC) | |
| Rollout and observation window | |

## 1. Authorization and release gate

- [ ] The [Staging Checklist](STAGING_CHECKLIST.md) is approved with no expired
      exception or unresolved security/data-integrity finding.
- [ ] Required CI gates completed successfully for the recorded source commit.
- [ ] The production candidate digest exactly matches the approved staging digest.
- [ ] Release scope, risk, affected modules, dependencies, migrations, and external
      contracts are understood by the deployment team.
- [ ] Manual production approval is recorded from the authorized approver.
- [ ] Separation of approval and execution is maintained for high-risk changes where
      practical.
- [ ] Operators, on-call owner, database owner, security owner, and escalation contacts
      are available for the full rollout and observation window.
- [ ] Unrelated high-risk changes are frozen for the release window.
- [ ] Customer/operator communication and maintenance status are prepared when needed.

Evidence/notes:

```text

```

## 2. Artifact, provenance, and capacity

- [ ] Artifact provenance links the immutable digest to the source commit, CI run,
      toolchain, base image, test evidence, and release approval.
- [ ] The image is pulled from the approved registry by digest; no production build or
      mutable-only tag is used.
- [ ] Vulnerability findings are resolved or covered by an approved risk acceptance
      with owner, compensating control, and expiry.
- [ ] The JDK/runtime and container base are approved and supported.
- [ ] Production resource requests/limits, instance count, connection pools, timeouts,
      queue consumers, and scaling bounds have been reviewed for the change.
- [ ] Sufficient database, storage, cache, queue, and log capacity exists through the
      observation period and expected traffic peak.
- [ ] The last approved production digest remains available for rollback where schema
      compatibility permits it.

Evidence/notes:

```text

```

## 3. Production configuration and secret readiness

- [ ] `SPRING_PROFILES_ACTIVE=production` is the only active environment profile.
- [ ] Production startup configuration contains no local/dev/staging endpoints,
      credentials, buckets, issuer clients, CAPTCHA keys, or placeholder values.
- [ ] PostgreSQL, Redis, object storage, OIDC, payment, CAPTCHA, notification, and
      integration configuration points only to approved production resources.
- [ ] All secret values come from the approved secret manager/workload identity;
      application data stores credential references only.
- [ ] Secret references and versions—not values—are recorded in the release evidence.
- [ ] Secret injection does not expose values in manifests, command lines, CI output,
      process inspection, logs, actuator, or support bundles.
- [ ] Expiring certificates, provider credentials, signing keys, and encryption keys
      remain valid beyond the approved operating window.
- [ ] Feature flags and optional integrations have explicit production values and
      owners; inactive optional channels remain inactive unless approved.
- [ ] Configuration rollback or forward-correction steps are documented.

Evidence/notes:

```text

```

## 4. Network and application security baseline

- [ ] HTTPS is mandatory and trusted ingress/forwarded-header behavior is explicit.
- [ ] CORS contains only exact approved production origins; cookie flows enforce CSRF
      and Secure/HttpOnly/SameSite policy.
- [ ] JWT issuer, audience, lifetime, not-before, disabled-user, permission, and scope
      validation use production identity configuration.
- [ ] Public rate limits and CAPTCHA/Turnstile protection are enabled where required.
- [ ] OpenAPI/Swagger, debug endpoints, stack traces, verbose errors, and unsafe
      actuator endpoints are disabled.
- [ ] Security headers, request IDs, output encoding, input validation, pagination
      limits, and safe sorting/filtering are active.
- [ ] Database, Redis, object storage administration, secret manager, and internal
      services are private and restricted by workload identity/network policy.
- [ ] Sensitive files are private; download requires service-layer authorization and
      audit, with short-lived signed access where applicable.
- [ ] Payment verification, webhook signatures, raw payload restrictions, inbox
      deduplication, and outbox reliability fail closed.
- [ ] Production logs and traces cannot contain tokens, OTPs, credentials, card data,
      CV/document contents, or unrestricted personal/provider payloads.

Evidence/notes:

```text

```

## 5. Backup, restore, and recovery readiness

- [ ] A current encrypted production backup/recovery point exists and its identifier,
      completion time, retention, and access controls are recorded.
- [ ] Recent restore-exercise evidence demonstrates the backup mechanism is recoverable
      within approved recovery objectives.
- [ ] Database and object-storage recovery dependencies are included where required;
      audit/security evidence continuity is understood.
- [ ] The release-specific rollback or forward-fix plan identifies decision thresholds,
      operators, commands/runbook references, validation, and data-loss implications.
- [ ] Application rollback compatibility with the post-migration schema is proven; if
      incompatible, containment and forward-fix steps are approved.
- [ ] Recovery accounts for in-flight requests, orders/payments, provider callbacks,
      uploads, notifications, and inbox/outbox events.
- [ ] Emergency identity/access is not pre-enabled; the controlled break-glass process
      is available to authorized operators.
- [ ] Incident response, credential rotation, evidence preservation, and communications
      procedures are accessible to the team.

Evidence/notes:

```text

```

## 6. Database migration authorization

- [ ] Flyway migrations are reviewed, versioned, forward-only, and validated in CI and
      staging without alteration after application.
- [ ] Production pre-migration version and expected post-migration version are recorded.
- [ ] Migration duration, locks, backfill volume, index/constraint impact, and required
      headroom were measured in staging with representative scale.
- [ ] Expand–migrate–contract ordering remains compatible with every application and
      worker version that may run during the rollout.
- [ ] Before/after row-count and domain-invariant queries are approved and contain no
      sensitive values in evidence.
- [ ] A single controlled migration job/operator is assigned; application replicas
      cannot race schema migration.
- [ ] No destructive shortcut, `flyway clean`, manual history-table edit, applied-file
      rewrite, or unapproved data deletion is included.
- [ ] Append-only audit/history, UUID identity, foreign keys, monetary precision,
      timestamps, bilingual data, and deduplication constraints remain protected.
- [ ] The forward-fix migration strategy is ready if a post-application defect appears.

Evidence/notes:

```text

```

## 7. Observability and alert readiness

- [ ] Dashboards identify environment, version/digest, instance health, request rate,
      errors, latency, saturation, database/cache/storage health, and queue backlog.
- [ ] Critical business indicators cover changed order, payment, complaint, file,
      recruitment, HR, notification, and integration flows as applicable.
- [ ] Request/correlation IDs propagate through ingress, application, workers, audit,
      and integration processing.
- [ ] Audit and `SecurityEvent` pipelines are healthy and append-only protection is
      verified.
- [ ] Alert routes for availability, authentication abuse, scope probing, malicious
      uploads, invalid webhooks, audit failure, retry exhaustion, backup/scan failure,
      and dependency failure reach the active on-call owner.
- [ ] Release thresholds and stop/rollback triggers are recorded before deployment.
- [ ] Log/metric/trace retention, access, redaction, clock synchronization, and alert
      delivery are operational.
- [ ] The observation window is staffed and long enough to cover asynchronous work and
      provider callbacks affected by the release.

Evidence/notes:

```text

```

## 8. Pre-deployment go/no-go

- [ ] Current production health is stable; there is no unresolved incident that makes
      this change unsafe.
- [ ] Backup, configuration, secret, migration, monitoring, and recovery evidence has
      been independently reviewed.
- [ ] The exact artifact digest and deployment target have been verbally/read-back
      confirmed by operators.
- [ ] Change window, sequence, traffic steps, health thresholds, and abort authority
      are understood.
- [ ] Required provider/vendor status is healthy and no incompatible maintenance is in
      progress.
- [ ] The authorized approver records **GO** immediately before execution.

Go/no-go decision, approver, and time (UTC):

```text

```

## 9. Controlled deployment execution

- [ ] Deployment start time and operators are recorded in the change record.
- [ ] Approved Flyway migrations run once and finish at the expected version; invariant
      checks pass before traffic proceeds.
- [ ] New instances start without traffic using the approved digest and configuration.
- [ ] Liveness succeeds and readiness accurately gates traffic without exposing
      sensitive health details.
- [ ] A canary or smallest safe traffic increment is used when supported.
- [ ] Errors, latency, saturation, database health, audit writes, queues, authentication
      denials, and business indicators remain within thresholds at each increment.
- [ ] Traffic increases only after the assigned observer explicitly approves the next
      step.
- [ ] Old instances drain gracefully; in-flight requests and asynchronous processing
      are not terminated or duplicated.
- [ ] No ad-hoc production database, secret, configuration, or container edit is used
      to bypass a failed step.
- [ ] Deployment completion time, final instance set, digest, profile, and migration
      version are recorded.

Execution log/evidence:

```text

```

## 10. Post-deployment technical verification

- [ ] All production instances run the approved digest and production profile.
- [ ] Liveness/readiness and load-balancer registration are healthy across instances.
- [ ] PostgreSQL, Redis, storage, OIDC, secret retrieval, CAPTCHA, and enabled provider
      connections are healthy.
- [ ] Representative anonymous public request returns only active/published safe data.
- [ ] Representative customer request enforces authentication and self-access.
- [ ] Representative management request enforces permission and scope; denied access
      fails safely.
- [ ] English and Arabic response locale/direction plus localized safe-error behavior
      are correct.
- [ ] A release-relevant critical business flow completes using a synthetic or approved
      operational verification account without contaminating business reporting.
- [ ] Audit/security events, request IDs, logs, metrics, traces, and alerts capture the
      verification without sensitive data.
- [ ] Migration invariant and integration/inbox/outbox health checks remain valid.

Evidence/notes:

```text

```

## 11. Business and security observation

- [ ] Release-relevant order pricing/state, payment verification, complaint,
      recruitment, HR, file, content, notification, and integration indicators remain
      correct during the full observation window.
- [ ] No unexpected permission denial, scope leakage, public data exposure, client
      payment-state acceptance, duplicate external processing, or audit gap appears.
- [ ] Error/latency/resource and dependency metrics remain within agreed baselines.
- [ ] Provider callbacks, scheduled/async work, outbox retry, and inbox deduplication
      have passed at least one relevant processing cycle where applicable.
- [ ] On-call and business validator confirm there is no hidden operational regression.
- [ ] Any warning or accepted deviation is recorded with impact, owner, action, due
      date, and approval.

Evidence/notes:

```text

```

## 12. Abort, rollback, or incident decision

Stop traffic progression and assess rollback/containment if readiness fails, thresholds
are breached, migration invariants fail, audit evidence is unavailable, security
controls are absent, sensitive data may be exposed, or a critical flow is incorrect.

- [ ] Abort authority and decision owner remain available.
- [ ] Application rollback uses the last approved immutable digest only when schema and
      integration compatibility are proven.
- [ ] Database recovery uses an approved forward-fix or restore procedure—never altered
      Flyway history or casual reverse SQL.
- [ ] Traffic/integrations are contained before recovery when continued processing may
      expand confidentiality, integrity, payment, or duplication harm.
- [ ] Inbox/outbox, provider callbacks, payments, uploads, and partially completed
      operations are reconciled after recovery.
- [ ] A security/operational incident is opened when material confidentiality,
      integrity, evidence, or availability may be affected.
- [ ] Stakeholder communication records facts and impact without exposing sensitive
      evidence.

Decision and timeline (continue / abort / rollback / forward-fix / incident):

```text

```

## 13. Closure and sign-off

- [ ] The full observation window completed successfully.
- [ ] Final artifact digest, migration version, configuration change references,
      deployment times, operators, and evidence are recorded.
- [ ] Temporary deployment privileges, elevated access, flags, and maintenance bypasses
      are removed.
- [ ] Temporary synthetic records/files/messages are safely removed or clearly marked
      under approved procedures without deleting required audit evidence.
- [ ] Dashboards and alerts remain owned after release; outstanding actions have owners
      and deadlines.
- [ ] Documentation, runbooks, support notes, and known issues are updated where needed.
- [ ] Release and business owners accept the production result.

| Sign-off | Name | Date/time (UTC) | Decision/comment |
| --- | --- | --- | --- |
| Deployment operator | | | |
| Release owner | | | |
| Technical validator | | | |
| Security/on-call validator | | | |
| Database/migration validator | | | |
| Business validator | | | |
| Production approver | | | |

Final result: **SUCCESS / ROLLED BACK / FORWARD-FIXED / INCIDENT OPENED**

Open actions, owners, and due dates:

```text

```

## References

- [Deployment](DEPLOYMENT.md)
- [Staging Checklist](STAGING_CHECKLIST.md)
- [Security Operations](../security/SECURITY_OPERATIONS.md)
- [Migration Policy](../database/MIGRATION_POLICY.md)
- [Audit Logging](../security/AUDIT_LOGGING.md)
- [Authentication](../security/AUTHENTICATION.md)
- [File Upload Security](../security/FILE_UPLOAD_SECURITY.md)
- [Arabic Support](../i18n/ARABIC_SUPPORT.md)

