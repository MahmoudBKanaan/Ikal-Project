# Backup and Restore Notes

These notes define the SKB v3 backup and restore contract for IKAL production data.
Production backups are mandatory, but a successful backup job is not proof of
recoverability. Restores must be exercised, measured, validated, and evidenced.

This repository does not contain production identifiers, credentials, retention
periods, legal holds, recovery objectives, or provider-specific commands. Those belong
in the approved restricted operations plan.

## Objectives and ownership

Assign named owners for database backup, object storage, audit/security evidence,
application recovery, secret/key recovery, restore approval, and privacy retention.
The restricted plan must define:

| Requirement | Approved value |
| --- | --- |
| Recovery point objective (RPO) by data class | |
| Recovery time objective (RTO) by service | |
| Backup frequency and retention | |
| Restore-test frequency | |
| Backup isolation/region/account | |
| Encryption key owner and recovery method | |
| Legal hold and deletion rules | |
| Restore approvers/operators | |

Objectives must include asynchronous provider callbacks and the time needed to
reconcile changes after the selected recovery point.

## Recovery inventory

| Component | Recovery expectation |
| --- | --- |
| PostgreSQL | Authoritative business, permission/scope, audit, inbox/outbox, and metadata state; encrypted backup and point-in-time recovery where approved |
| Private object storage | Protected file objects/versions recovered consistently with database references |
| Audit/security evidence | Protected append-only retention independent of one application instance |
| Secret manager and keys | Provider-supported protected recovery; never export values into repository backups |
| Deployment configuration | Versioned source plus protected runtime configuration, artifact digest, and secret references |
| Application artifacts | Approved immutable JAR/images retained for compatible rollback/recovery |
| Redis | Cache/transient coordination, not business truth; rebuild unless explicitly documented otherwise |
| External providers | Reconcile through trusted provider APIs/events; IKAL backups do not restore provider systems |

Every new module identifies its authoritative data, object references, external truth,
retention needs, and restore invariants. Business truth must not exist only in an
ephemeral filesystem, cache, container, or unretained queue.

## Backup security

- Encrypt backups in transit and at rest using approved keys.
- Separate backup administration from application runtime access.
- Use individual MFA-protected, least-privilege operator identities.
- Isolate copies from the primary failure domain/account where feasible.
- Use immutability/object lock or equivalent deletion protection where approved.
- Monitor creation, replication, retention, expiry, encryption, access, and restore.
- Audit policy changes, restores, exports, downloads, and destructive actions.
- Never put credentials, passwords, tokens, card data, or decryption material in source,
  scripts, logs, tickets, commands, or evidence notes.
- Protect backups containing personal, document, payment, or provider data at least as
  strongly as the source.
- Apply approved retention, deletion, and legal hold; indefinite retention is not a
  default security control.

## PostgreSQL backups

Use provider-managed snapshots/base backups plus transaction-log or point-in-time
recovery where required by the RPO. Verify coverage of IKAL schemas, Flyway history,
extensions, constraints, functions/triggers, append-only protections, and database
configuration/roles needed for secure reconstruction.

For each cycle, retain non-sensitive evidence of database/environment and backup IDs,
UTC start/completion and recoverable range, backup type/status/size, encryption-key
reference, retention expiry, replication status, integrity result, alert delivery, and
operator/system identity.

Do not run `flyway clean`, overwrite Flyway history, or use logical export as the sole
strategy unless it is proven to preserve all required database behavior. Never restore
over a healthy source merely to test a backup.

## Object-storage protection

Database and file recovery must be designed together. `FileAsset` metadata without its
private object is incomplete; an object without authorized metadata must not become
publicly accessible.

- Preserve generated object key, version/checksum, encryption metadata, and lifecycle.
- Restrict recovery of CVs, employee documents, legal certificates, and sensitive files.
- Never use an original/display filename as a restore path or object key.
- Preserve quarantine/rejected/scan state; restore must not mark unscanned content safe.
- Verify selected cross-region/account copies and versioning.
- Coordinate object deletion with database retention, legal hold, and backup expiry.

## Monitoring and backup failure

Alert on missed schedules, failed/partial backup, replication lag, expired recovery
coverage, unexpected size change, key failure, retention change, unauthorized access,
restore failure, and unavailable append-only evidence.

On failure:

1. establish the last recoverable point and RPO exposure;
2. preserve error/audit evidence without sensitive values;
3. retry only when it cannot overwrite or hide failed evidence;
4. create replacement coverage or repair replication;
5. escalate breaches of RPO, integrity, compliance, or ransomware protections;
6. document cause, duration, affected recovery range, and corrective action.

Suspicious or prolonged failure follows
[Incident Response Notes](../security/INCIDENT_RESPONSE.md).

## Restore authorization

A production restore is a high-risk change or incident action. Before execution:

- [ ] Record incident/change ID, reason, systems, and business impact.
- [ ] Obtain named restore, data/privacy, database, and incident/change approval.
- [ ] Select and verify the recovery timestamp against the RPO.
- [ ] Document expected data loss and the reconciliation window.
- [ ] Confirm keys, restricted access, capacity, isolation, and clean artifacts.
- [ ] Prefer isolated validation or side-by-side recovery over overwriting the source.
- [ ] Freeze/redirect writes and pause consumers when processing could cause duplicates
      or inconsistency.
- [ ] Record artifact digest, configuration references, Flyway version, object recovery
      point, and provider reconciliation plan.
- [ ] Define validation, cutover, rollback, monitoring, communication, and evidence
      handling before starting.

Provider commands belong in a peer-reviewed restricted runbook and must not embed
passwords, secret values, or unchecked production identifiers.

## Isolated restore exercise

Restore tests use an isolated target that cannot send real notifications, payments,
orders, webhooks, or provider actions. Never restore production personal data into
local/dev or an inadequately controlled environment.

1. Record selected backups and expected recovery point.
2. Provision an isolated, access-controlled target.
3. Restore PostgreSQL and required object versions without public URLs.
4. Validate engine/settings, schemas, Flyway, extensions, constraints, triggers, and
   append-only protection before application traffic.
5. Deploy a compatible approved artifact with outbound integrations disabled.
6. Run the integrity checklist below using read-only checks first.
7. Measure achieved RPO, restore duration, validation duration, and total RTO.
8. Dispose of or retain the target under approved data, legal-hold, and audit policy.
9. Record gaps with owners/dates and repeat after material remediation.

## Restore integrity checklist

### Database and schema

- [ ] PostgreSQL starts cleanly and the recovery timestamp is documented.
- [ ] Flyway history matches the artifact and validates without changing history.
- [ ] Required tables, indexes, keys, constraints, functions, triggers, and append-only
      protection exist.
- [ ] UUID identity, scope relationships, soft deletion, timestamps, money/currency,
      and Arabic/English data remain intact.
- [ ] Approved row counts, referential checks, and invariants match or have explained
      post-recovery differences.
- [ ] Audit/security events and histories remain append-only and chronological.

### Business and modules

- [ ] Orders retain snapshots, totals, relationships, statuses/history, and payment
      references.
- [ ] Payments/refunds reconcile with trusted provider state.
- [ ] Inbox/outbox deduplication, retry, and external IDs can resume without duplicates.
- [ ] Complaint, notification, recruitment, HR, file, and content ownership/lifecycle/
      audit relationships remain valid.
- [ ] Roles, permissions, scopes, ownership, and self-access remain effective.
- [ ] Published public data remains separated from inactive/private personal data.

### Files, secrets, and providers

- [ ] Sampled active files resolve to expected private object versions/checksums;
      missing/orphan objects are reported.
- [ ] Scan/status/purpose and sensitive-download controls survive restoration.
- [ ] Arabic/English display filenames remain metadata, never storage paths.
- [ ] Secret references resolve securely; plaintext secrets are not restored from the
      database backup.
- [ ] Provider reconciliation identifies post-recovery-point events and transactions.

### Application and operations

- [ ] Compatible application startup and liveness/readiness succeed.
- [ ] Public, customer, and management checks preserve anonymous, self-access,
      permission, and scope boundaries.
- [ ] Arabic/English localization, direction, safe errors, and search behave correctly.
- [ ] Request IDs, audit/security writes, metrics, logs, and alerts work without leakage.
- [ ] Achieved RPO/RTO and every integrity gap are recorded and approved.

## Production recovery and cutover

1. Obtain commander/change authorization.
2. Establish final write freeze or traffic redirection and record the boundary.
3. Complete point-in-time database and object recovery to the approved point.
4. Repeat critical integrity checks and deploy the compatible immutable artifact.
5. Reconcile providers, payments/refunds, orders, callbacks, inbox/outbox, uploads, and
   notifications before enabling processors.
6. Re-enable traffic/workers in stages with readiness gates and monitoring.
7. Verify access controls, audit evidence, alerts, and business indicators throughout
   the observation window.
8. Record actual loss/replay, versions, actions, approvals, times, and outcome.

Never manufacture missing audit/payment/order truth or directly edit rows to make
recovery appear complete. Corrections use authorized services, controlled jobs, or
forward Flyway migrations with audit and reconciliation evidence.

## Point-in-time reconciliation

A restore to time `T` omits later IKAL changes while providers may have continued.
Reconcile from `T` to the write freeze/current time using trusted references:

- payment authorization, capture, failure, and refund;
- platform orders and idempotency keys;
- inbox events, outbox deliveries/retries, and callbacks;
- file objects and `FileAsset` metadata;
- notification delivery attempts;
- user/role/scope administration and credential rotation;
- audit/security evidence retained outside the database.

Replay only through idempotent authorized paths. Do not replay raw events until
signature, ownership, ordering, and existing side effects are understood.

## Retention, deletion, and legal hold

Retention follows approved operational/legal need by data class. Legal hold overrides
routine expiry only through authorization. Backup deletion includes replicas/copies
and is audited.

Deletion/anonymization may not immediately rewrite immutable backups. Privacy design
must define isolation, expiry, restricted restore, and reapplication of deletion or
anonymization after recovery. Do not retain indefinitely merely because deletion is
operationally difficult.

## Restore evidence template

```text
Exercise / incident / change ID:
Environment and isolated target:
Backup IDs and recovery timestamp (UTC):
Database/object/config/artifact scope:
Approvers and operators:
Start / restore complete / validation complete (UTC):
Expected and achieved RPO / RTO:
Artifact digest and Flyway version:
Validation evidence references:
Missing/orphan/inconsistent records:
Provider reconciliation window/result:
Sensitive-data controls and target disposal:
Gaps, actions, owners, due dates:
Final decision and approvals:
```

## Related documentation

- [Deployment](DEPLOYMENT.md)
- [Staging Checklist](STAGING_CHECKLIST.md)
- [Production Checklist](PRODUCTION_CHECKLIST.md)
- [Migration Policy](../database/MIGRATION_POLICY.md)
- [Security Operations](../security/SECURITY_OPERATIONS.md)
- [Incident Response Notes](../security/INCIDENT_RESPONSE.md)
- [Audit Logging](../security/AUDIT_LOGGING.md)
- [File Upload Security](../security/FILE_UPLOAD_SECURITY.md)

