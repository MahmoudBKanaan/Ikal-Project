# Security Operations

This runbook defines how IKAL operates, monitors, and responds to security controls in
production and production-like environments. It implements the operational aspects of
SKB v3 sections 9–11. Application control details remain authoritative in the linked
security documents.

## Operating principles

- Deny by default and grant least privilege through permissions plus access scopes.
- Enforce authentication, permission, scope, ownership, object state, and sensitive
  field rules in backend services.
- Protect audit and security records as evidence and retain them under approved policy.
- Keep secrets outside source, images, logs, tickets, and database business rows.
- Use approved deployments and migrations. Direct production database edits are
  prohibited except through the emergency procedure below.
- Never use real customer or employee data in local/dev. Staging must not contain
  unmasked production personal data.
- Preserve request IDs across proxy, application, worker, and integration logs without
  logging sensitive payloads.

## Responsibilities and access

Before launch, assign named people or on-call roles for incident command, application
operations, security, database operations, and communications/privacy. One person may
fill multiple roles in a small team, but approval and execution should be separated
for high-risk changes whenever practical.

Production access uses individual identities, MFA for privileged users, short-lived
sessions or credentials, and the minimum required environment role. Shared accounts
are prohibited. Emergency access is time-bound, approved, logged, reviewed after use,
and immediately removed. System administrators do not automatically receive
HR-sensitive, financial, legal-approval, or unrestricted business scopes.

Review privileged users, role/scope assignments, service identities, secret access,
database and object-storage access, and CI/CD deploy rights on an approved schedule
and after role changes. Remove stale access promptly and retain review evidence.

## Production security baseline

Before production traffic is enabled, verify:

1. HTTPS is mandatory and trusted proxy/forwarded-header configuration is explicit.
2. CORS contains only approved origins; cookie flows have CSRF protection.
3. JWT issuer, audience, expiry, and not-before validation are enabled.
4. Public forms have rate limits and CAPTCHA/Turnstile where abuse risk exists.
5. Security headers, safe errors, pagination limits, and request IDs are active.
6. OpenAPI/Swagger, debug endpoints, verbose errors, and stack traces are disabled.
7. Secrets come from an approved secret manager; only references are persisted.
8. Object storage is private by default. Sensitive downloads require authorization,
   short-lived signed access where used, and an audit event.
9. File size, extension, MIME, magic-byte, executable-content, and scan-state checks
   are enforced before a file becomes available.
10. Payment status is trusted only from provider verification or a signature-verified
    webhook; card numbers and CVV are never stored.
11. Backups, restore procedures, monitoring, alert delivery, append-only audit
    protections, and retention controls are enabled and verified.

Record the control owner, last verification date, evidence location, and any approved
exception. Exceptions require a risk statement, compensating control, owner, approval,
and expiry date.

## Monitoring and alerting

Establish environment-specific thresholds and send actionable alerts to an owned
on-call channel. Monitoring must cover:

| Signal | Examples | Initial response |
| --- | --- | --- |
| Authentication abuse | Repeated login failures, lockouts, OTP abuse, refresh-token reuse | Throttle/block, preserve evidence, assess compromise |
| Authorization abuse | Sensitive permission denials, scope probing, cross-owner attempts | Identify actor/target and contain suspicious identity |
| Public API abuse | Rate-limit or CAPTCHA failures, spam, unusual enumeration | Tighten edge controls and check for exposure |
| Application attacks | Validation bursts, traversal, unsafe markup, malicious uploads | Quarantine, block, and search for successful activity |
| Payment/integration risk | Invalid webhook signatures, provider mismatch, outbox retry exhaustion | Stop unsafe processing and verify trusted provider state |
| Privileged activity | Role/scope changes, sensitive reads/exports, refunds | Confirm authorization and business reason |
| Evidence failure | Audit write failure, missing request IDs, log-pipeline interruption | Restore evidence collection and investigate the gap urgently |
| Platform risk | Error/latency spikes, storage/queue/backup/virus-scan failure | Stabilize safely and assess integrity impact |

Alerts include time, environment, stable event/error code, correlation ID, affected
component, and a non-sensitive summary. Never include passwords, OTPs, tokens,
authorization headers, cookies, card data, secrets, sensitive document contents, or
unrestricted provider payloads. Test alert routes regularly; a dashboard without an
owned alert and response procedure is not a production control.

## Audit and security-event review

`AuditEvent` records legitimate sensitive business activity. `SecurityEvent` records
suspicious or defensive activity. Audit records are append-only; security-event core
data is append-only and only the documented resolution marker may change.

Review high-risk events promptly, including suspicious login/OTP activity, sensitive
permission denial, user/role/scope administration, price changes, cancellation/refund,
payment changes, complaint closure/reply, recruitment status, employee sensitive
reads/updates, sensitive file downloads, publication/legal changes, and bulk exports.

A resolution identifies reviewer, time, classification, evidence references,
containment/remediation, and follow-up without rewriting the original event. Audit-log
reads and exports require explicit permission and scope; bulk exports are audited.

## Incident response

Treat suspected unauthorized access, credential exposure, personal-data disclosure,
payment manipulation, malicious file execution, audit tampering, or material abuse as
a security incident.

1. **Triage:** open a restricted record; assign severity, commander, start time,
   potentially affected systems/data, and a correlation timeline.
2. **Contain:** revoke affected identities/tokens, block traffic, pause unsafe workers
   or integrations, quarantine files, and restrict affected storage.
3. **Preserve evidence:** retain append-only events, relevant edge/application/cloud
   logs, deployment records, database audit evidence, and provider references. Record
   collection time and custodian; do not copy secrets into chat or tickets.
4. **Eradicate and recover:** remove the cause, rotate credentials, patch through
   approved change control, restore verified data if needed, validate integrity, and
   increase monitoring before normal operation resumes.
5. **Notify:** involve business, legal/privacy, providers, or affected parties under
   approved Saudi PDPL and contractual procedures. Engineers do not improvise legal
   notification deadlines or content.
6. **Review:** document cause, affected records, timeline, control failures, actions,
   owners, and due dates; verify durable remediation.

Severity definitions, contacts, escalation timers, notification rules, and evidence
locations belong in the restricted organization incident plan, not this repository.

The detailed triage, containment, evidence, recovery, closure, and working-record
template is in [Incident Response Notes](INCIDENT_RESPONSE.md).

## Secret and credential lifecycle

Inventory each secret by owner, purpose, environment, consumer, secret-manager
reference, rotation method, and last/next rotation date. Persist only references such
as `credentialSecretRef`.

For planned rotation:

1. authorize the change and confirm rollback or dual-key support;
2. create the replacement in the secret manager;
3. update the deployment reference without printing the value;
4. deploy/reload and verify with non-sensitive evidence;
5. revoke the old credential after the approved overlap;
6. verify the old credential is denied and record completion.

For suspected exposure, revoke first when operationally safe, contain the identity,
rotate dependent credentials, search evidence for use, and open an incident. Cover
provider credentials, webhook keys, OIDC client material, database/cache/storage
identities, CI/CD credentials, CAPTCHA keys, and encryption keys. Encryption-key
rotation requires an approved re-encryption and recovery plan.

## Vulnerability and dependency handling

CI dependency and image scanning informs triage but does not replace review. Validate
reachability/exposure, assign severity and owner, choose an upgrade or mitigation, and
set a due date. Immediately escalate high-risk exploitable findings; containment may
require traffic restriction or isolation.

Patch operating systems, runtimes, frameworks, libraries, and container bases through
the reviewed pipeline. Emergency patches still require approval, evidence, rollback,
and verification. Accepted risk must record scope, rationale, compensating controls,
approver, and expiry; findings are not permanently suppressed without review.

## Backup, restore, and continuity

Back up production data and required configuration metadata to encrypted,
access-controlled storage with retention/deletion policies. Monitor backup jobs and
alert on failure. A successful backup job is not proof of recoverability.

Run scheduled restore exercises in an isolated, appropriately controlled environment.
Verify database consistency, Flyway state, object references, critical records, and
application startup. Record achieved recovery point/time, gaps, and remediation. Never
restore production personal data into local/dev or an inadequately controlled system.

Plan continuity for identity, secret manager, storage, payment, CAPTCHA, cache, and
queues. Fail closed for authorization, payment/signature verification, secret
retrieval, and sensitive-file access. Include audit/security evidence in continuity
planning.

Detailed backup inventory, restore exercises, integrity validation, reconciliation,
and evidence procedures are in
[Backup and Restore Notes](../deployment/BACKUP_RESTORE.md).

## Production changes and emergency database access

Normal changes use version control, reviewed Flyway migrations, CI evidence, manual
production approval, risk-appropriate backups, and post-deployment monitoring. Never
edit an applied migration.

Direct production database access is a last resort. Document why normal deployment is
insufficient, exact scoped statements, reviewer/approver, recovery point, affected
records, expected result, rollback, and validation. Use an individual time-limited
identity and a transaction where possible. Capture query/result metadata without
sensitive values, audit the access, revoke it afterward, and convert durable changes
into a normal migration. Complete a post-action review.

## Data retention and privacy operations

Retention schedules require business/legal approval for customer, applicant, employee,
audit, security, file, and integration data. Legal hold overrides routine deletion
only through an approved process.

Deletion/anonymization accounts for database rows, object storage, search material,
caches, replicas, backup lifecycle, and downstream processors. Preserve records needed
for audit/legal integrity while removing or pseudonymizing data no longer required.
Verify results and audit sensitive administrative actions.

## Routine cadence

- **Continuously:** alert delivery, audit pipeline, backups, upload scanning, rate
  limits, integration failures, and platform health.
- **Each release:** dependency/image findings, configuration drift, migration evidence,
  debug/OpenAPI state, secret references, and security regression evidence.
- **Regularly:** privileged access and high-risk event reviews, restore/alert exercises,
  credential rotation, retention execution, and incident tabletop tests.
- **After personnel, vendor, or architecture change:** remove access and update
  credentials, data-flow/threat review, contacts, and runbooks.

The restricted production operations plan defines exact frequencies and evidence
retention based on risk and applicable obligations.

## Related documentation

- [Authentication](AUTHENTICATION.md)
- [Security Model](SECURITY_MODEL.md)
- [Permission Model](PERMISSION_MODEL.md)
- [Access Scopes](ACCESS_SCOPES.md)
- [Access Policy](ACCESS_POLICY.md)
- [Audit Logging](AUDIT_LOGGING.md)
- [File Upload Security](FILE_UPLOAD_SECURITY.md)
- [Deployment](../deployment/DEPLOYMENT.md)
- [Migration Policy](../database/MIGRATION_POLICY.md)
