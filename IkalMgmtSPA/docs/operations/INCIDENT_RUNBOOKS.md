# IFM incident runbooks

Status: **draft procedures; contacts and thresholds pending approval**

For every incident: declare environment/release, assign incident commander, preserve
safe request/correlation IDs, stop risky mutations when authority is uncertain, record
timeline/decisions, and never request credentials or unnecessary PII.

## Login outage

Confirm scope (single identity versus aggregate), health classification and release.
Disable repeated login attempts if rate limiting or provider health is uncertain.
Check backend auth and approved identity provider status. Roll back the frontend only
when evidence ties the outage to its release. Do not weaken authentication or reveal
whether an account exists.

## Refresh failure

Stop refresh storms, preserve the single-flight queue, and fail to secure logout when
session validity cannot be established. Check cookie/CORS/CSRF/origin policy and
backend revocation health. Never move tokens into browser persistence as a workaround.

## Permission or scope mismatch

Treat backend authorization as final. Cancel mutations, clear incompatible caches and
refresh the session projection. Record affected permission, scope type and safe IDs;
do not expose hidden resource existence. Escalate suspected cross-scope disclosure as
a security incident.

## API contract break

Feature-disable affected routes, retain the failing frontend/backend/OpenAPI identities,
and run expand/migrate/contract recovery. Do not coerce unknown fields/states or deploy
an unreviewed generated client. Roll back only to a matrix-approved pairing.

## File provider outage

Disable upload/download features requiring unavailable signing, storage or scanning.
Keep pending files inactive and do not bypass malware scanning. Signed URLs are never
copied into tickets or logs. Reconcile incomplete tickets through backend-owned state.

## Stale order board

Display a persistent stale-data warning, stop implying live status, and prevent
duplicate transitions. Check visibility-aware polling/realtime health and backend
freshness. Operators must use the approved fallback channel; the browser must not
invent order state.

## Bad deployment

Stop rollout, disable newly activated flags, and switch to the recorded previous
immutable artifact if its backend pairing remains approved. Do not rebuild during
rollback. Validate login/bootstrap/scope/core read and the approved safe mutation,
then record artifact digests and incident outcome.
