# Delivery Board operational runbook

Status: BLOCKED TEMPLATE — not approved for operational use.

Owner, on-call group, backend reviewer, security/privacy reviewer, activation date,
service dependencies, dashboards, alerts, and evidence links are unassigned. The
`deliveryOrchestration` flag must remain false until every section is approved and
tested in staging.

## Required activation procedure

1. Verify ADR-021 is accepted and IFM-BE-016 plus the frozen OpenAPI baseline pass.
2. Verify permission/scope isolation and no access expansion across two brand scopes.
3. Verify privacy controls, masking, logs, analytics, retention, route/contact access,
   and any approved location source.
4. Exercise assignment conflicts, lifecycle rejection, rate limits, offline/reconnect,
   stale data, delayed events, dependency failure, and safe rollback.
5. Verify Arabic/English desktop, tablet, mobile, keyboard, screen-reader, reflow, and
   non-map alternatives.
6. Enable staging for an approved test cohort, observe agreed health metrics, then
   obtain the five SCR-19-099 evidence links before any production activation.

## Required incident procedure

The approved runbook must define severity and escalation, disable/rollback authority,
how to stop polling or realtime traffic, stale-board warnings, courier/customer privacy
incident handling, support correlation IDs, audit preservation, communication, and
recovery validation.

## Required observability

Only privacy-reviewed aggregate service health, latency, error, reconnect, assignment
conflict, and lifecycle-rejection metrics may be emitted. Customer/courier identities,
phones, addresses, coordinates, routes, notes, tokens, signed URLs, and payloads are
prohibited from logs, analytics, traces, and breadcrumbs.
