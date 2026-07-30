# Incident Response Notes

These notes are the repository-safe incident response playbook for IKAL backend
security and data incidents. They implement the response expectations in SKB v3
sections 9–11 and expand the procedure in
[Security Operations](SECURITY_OPERATIONS.md).

This document contains no real contacts, credentials, infrastructure identifiers,
legal deadlines, or sensitive investigation locations. Those belong in the restricted
organization incident plan.

## When to open an incident

Open or escalate an incident when there is suspected or confirmed:

- unauthorized authentication, account takeover, token or OTP abuse;
- permission, scope, ownership, or sensitive-field access bypass;
- exposure of customer, applicant, employee, payment, document, or provider data;
- credential, signing key, token, certificate, or secret-reference compromise;
- payment manipulation, unverified paid state, refund abuse, or invalid webhook use;
- malicious upload execution, scan bypass, or unauthorized sensitive-file download;
- public endpoint enumeration, spam, denial of service, or rate-limit/CAPTCHA bypass;
- duplicate external order/event processing with material business impact;
- audit/security-event loss, modification, deletion, or disabled evidence collection;
- unauthorized production change, direct database edit, or migration/data corruption;
- material loss of availability where security, integrity, or recovery is uncertain.

When uncertain, create a restricted preliminary record and triage it. Do not delay
containment solely because the full impact is unknown.

## Severity guide

Severity is provisional and may change as evidence develops.

| Severity | General meaning | Typical handling |
| --- | --- | --- |
| `SEV-1` Critical | Active or widespread compromise, sensitive-data exposure, payment/integrity manipulation, destructive loss, or critical control failure | Immediate incident command, containment, executive/security/privacy escalation |
| `SEV-2` High | Confirmed compromise with limited scope, credible high-risk exposure, or major availability/evidence failure | Urgent coordinated response and continuous ownership |
| `SEV-3` Medium | Contained suspicious activity or limited security defect without confirmed material exposure | Assigned owner, timely investigation and remediation |
| `SEV-4` Low | Attempted abuse blocked by controls, minor weakness, or informational event requiring tracking | Normal security queue and trend review |

Do not downgrade because an attacker failed if the event reveals a missing critical
control. Privacy/legal classification is determined by authorized business and legal
owners, not by technical severity alone.

## Roles

Assign roles explicitly at incident start:

- **Incident commander:** owns priorities, decisions, cadence, and handoffs.
- **Technical lead:** coordinates investigation, containment, recovery, and validation.
- **Security lead:** guides threat analysis, evidence preservation, and eradication.
- **Database/data owner:** assesses data integrity, migrations, backups, and recovery.
- **Communications/privacy contact:** coordinates internal, contractual, regulatory,
  provider, and affected-party decisions with authorized legal/business owners.
- **Scribe:** maintains the timestamped timeline, decisions, evidence references, and
  action owners.

One person may fill multiple roles in a small response, but the commander and scribe
must remain clear. Use individual identities; never share emergency credentials.

## First-response checklist

- [ ] Create a restricted incident record and stable incident ID.
- [ ] Record reporter, detection source, first-known time, discovery time, environment,
      affected service, and current symptoms.
- [ ] Assign provisional severity, commander, technical/security leads, and scribe.
- [ ] Establish an approved restricted communication channel and meeting cadence.
- [ ] Record known affected identities, scopes, data classes, providers, and regions.
- [ ] Preserve request/correlation IDs, audit/security event IDs, deployment versions,
      provider references, and relevant time ranges.
- [ ] Decide immediate containment and explicitly record business/security tradeoffs.
- [ ] Notify required internal owners without sharing unnecessary sensitive evidence.
- [ ] Start a timestamped decision and action log in UTC.

## Triage questions

Determine, without waiting for perfect certainty:

1. Is suspicious activity still occurring?
2. Which identity, permission, scope, object, service, integration, or credential is
   involved?
3. What is the earliest and latest known activity?
4. Was a security control bypassed, disabled, misconfigured, or operating correctly?
5. What data could have been viewed, changed, exported, deleted, or duplicated?
6. Is payment, order, audit, or database truth potentially incorrect?
7. Can containment be applied narrowly without destroying evidence?
8. Are logs/audit records complete, trustworthy, time-synchronized, and retained?
9. Could the issue exist in other environments, tenants, brands, or integrations?
10. Which business, privacy, contractual, or provider decisions require escalation?

Separate confirmed facts, working hypotheses, and unknowns in every status update.

## Containment playbooks

Choose the smallest containment that stops harm. If narrow containment is uncertain,
prefer safety for authorization, payment verification, secrets, and sensitive files.

### Identity, token, or OTP compromise

- Disable the affected user/service identity and revoke active sessions or refresh
  tokens through the trusted identity system.
- Block or throttle abusive IP/device/phone patterns without treating IP alone as user
  identity.
- Preserve login, failure, OTP, lockout, token-subject, permission-denial, and request
  evidence. Never record token or OTP values.
- Review role/scope changes and sensitive actions performed during the exposure window.
- Require secure credential reset and MFA re-establishment where applicable.

### Permission, scope, or object-access bypass

- Disable the affected endpoint/feature or restrict affected identities while keeping
  unrelated safe service available.
- Identify the missing service-layer permission, scope, ownership, state, or field rule.
- Query audit evidence for every potentially affected company, brand, outlet, kitchen,
  customer, applicant, employee, and object—not only the reporter's example.
- Do not rely on controller restrictions as the remediation boundary.

### Secret or provider credential exposure

- Revoke/disable the exposed credential immediately when operationally safe.
- Rotate dependent credentials and signing material using the secret manager; update
  references without printing values.
- Search source history, build artifacts, CI logs, runtime logs, tickets, storage, and
  provider access history for exposure/use.
- Treat deletion from the current branch as insufficient if the secret entered history.
- Verify the old credential is rejected and monitor the replacement for abuse.

### Payment or webhook incident

- Pause affected payment/refund/webhook processing if trusted verification is uncertain.
- Reject client-supplied payment state and invalid/unverifiable signatures.
- Reconcile internal payments/orders against provider API or trusted provider records.
- Preserve provider IDs, signature-verification result, event IDs, inbox/outbox IDs,
  audit records, and timestamps—never raw card data or CVV.
- Coordinate refunds/corrections through authorized PaymentService operations with
  permission and audit; do not edit payment rows manually.

### File upload or sensitive download incident

- Quarantine affected objects and disable download while retaining evidence.
- Revoke outstanding signed URLs where supported and restrict the affected storage
  identity/prefix.
- Preserve file metadata, object key, hashes, scan results, access audit, and request
  IDs. Do not distribute malicious content or sensitive document bodies.
- Assess extension, MIME, magic-byte, executable-content, scan-state, authorization,
  and filename/header handling separately.

### External integration duplication or payload exposure

- Pause the affected account/channel consumer or outbox destination when continued
  processing can duplicate side effects or leak restricted payloads.
- Preserve external event/order IDs, integration account, inbox/outbox state, retry
  history, request IDs, and restricted raw-payload reference.
- Reconcile already-created orders/actions using idempotency keys and provider truth.
- Do not delete inbox/outbox evidence or replay events until duplicate behavior and
  downstream side effects are understood.

### Database, migration, or audit-integrity incident

- Stop the deployment, migration, or write path causing further damage.
- Restrict direct database access and preserve database/cloud access audit evidence.
- Record Flyway state, deployed digest, exact affected tables/versions, transaction
  status, row-count/invariant evidence, and recovery point.
- Never alter applied Flyway history or erase append-only evidence to make validation
  pass. Use an approved forward fix or recovery procedure.
- Treat unavailable or untrustworthy audit evidence as an incident impact, not only an
  observability defect.

## Evidence handling

Preserve evidence before destructive remediation where doing so does not allow harm to
continue. Use approved read-only collection methods and restricted storage.

Record for every evidence item:

- evidence ID and description;
- source system and environment;
- exact UTC time range;
- collector identity and collection time;
- query/tool and filters used;
- cryptographic hash for exported files where practical;
- restricted storage reference and access list;
- any transformation, redaction, or known gap.

Useful sources include append-only audit/security events, ingress/application/worker
logs, request IDs, deployment and CI records, identity-provider activity, secret-manager
access, database/cloud audit logs, object access/scan metadata, provider event
references, and inbox/outbox state.

Do not paste credentials, tokens, OTPs, authorization headers, cookies, raw card data,
CV/document contents, unrestricted personal data, or raw third-party payloads into
incident chat. Reference restricted evidence instead. Maintain the original time zone
and convert timeline entries consistently to UTC.

## Eradication and remediation

- Identify root cause and contributing control/process failures, not only the visible
  symptom.
- Patch through reviewed, version-controlled application/configuration/migration
  changes. Emergency changes still need approval and follow-up normalization.
- Rotate compromised credentials and verify revocation.
- Add or strengthen service-layer authorization, validation, idempotency, rate limits,
  audit, alerting, and tests appropriate to the cause.
- Search for the same weakness across similar endpoints/modules and historical events.
- Verify dependencies, images, and infrastructure configuration if exploitation may
  extend beyond application code.
- Assign every deferred improvement an owner, severity, due date, and tracking record.

## Recovery and validation

Recovery requires more than application health:

- confirm the approved application digest, configuration, secret versions, and Flyway
  state;
- verify database invariants, object state, audit continuity, and affected identities;
- reconcile orders, payments/refunds, provider callbacks, uploaded files,
  notifications, and inbox/outbox events;
- test representative authorized and denied flows, safe errors, Arabic/English behavior,
  and sensitive audit events;
- verify logs, metrics, alert delivery, backups, and dependency health;
- increase monitoring for recurrence through a defined observation window;
- obtain technical, security, data, and business approval before closure.

Restore data only under the approved backup/restore procedure with known recovery-point
and data-loss implications. Never restore production personal data into an inadequately
controlled environment.

## Communications and privacy escalation

Status updates state incident ID, severity, confirmed impact, affected services/data
classes, containment, current risk, decisions needed, actions/owners, and next update
time. Avoid speculation and sensitive technical detail outside the response group.

Potential personal-data exposure, employee/applicant records, payment matters, or
contractual provider obligations must be escalated promptly to authorized
business/legal/privacy owners. They determine Saudi PDPL, contractual, regulator,
provider, and affected-party notification requirements. Repository documentation must
not invent deadlines, recipients, or legal conclusions.

External communications require explicit authorization. Preserve what was communicated,
by whom, to whom, and when in the restricted incident record.

## Closure criteria

Do not close until:

- [ ] Harm is contained and unauthorized access/processing has stopped.
- [ ] Scope and impact are known to a reasonable, documented level.
- [ ] Required eradication and credential revocation/rotation are complete.
- [ ] Data, payment, order, file, integration, and audit integrity are reconciled.
- [ ] Services and controls are validated through the observation window.
- [ ] Required business/legal/privacy/provider decisions are recorded.
- [ ] Evidence is retained under approved access and retention policy.
- [ ] Root cause, contributing factors, and control gaps are documented.
- [ ] Corrective actions have owners, priorities, due dates, and verification criteria.
- [ ] Temporary access, bypasses, blocks, flags, and incident-only resources are safely
      removed or deliberately retained with approval.
- [ ] Final status and closure approval are recorded.

## Incident record template

```text
Incident ID:
Title:
Status / severity:
Environment:
Commander / technical lead / security lead / scribe:
Detected by / detected at (UTC):
Earliest known activity (UTC):
Affected services, identities, scopes, data classes, providers:

Confirmed facts:
Working hypotheses:
Unknowns:

Containment decisions and rationale:
Evidence references:
Data/payment/order/audit integrity assessment:
Communications/privacy escalation decisions:
Recovery and validation evidence:

Timeline (UTC):
- time — actor — action/observation/decision — evidence reference

Root cause and contributing factors:
Corrective actions (owner / priority / due date / verification):
Closure approvals and time (UTC):
```

## Related documentation

- [Security Operations](SECURITY_OPERATIONS.md)
- [Audit Logging](AUDIT_LOGGING.md)
- [Authentication](AUTHENTICATION.md)
- [Permission Model](PERMISSION_MODEL.md)
- [Access Scopes](ACCESS_SCOPES.md)
- [File Upload Security](FILE_UPLOAD_SECURITY.md)
- [Deployment](../deployment/DEPLOYMENT.md)
- [Production Checklist](../deployment/PRODUCTION_CHECKLIST.md)

