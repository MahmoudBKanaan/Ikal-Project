# IFM-BE-033 — Termination Workflow

Define a server-authoritative, scoped employee termination workflow.

The contract must define the exact termination permission; valid source states and
transitions; reason taxonomy; effective date/time; approval and separation-of-duty
rules; pending work, asset, outlet and document handoff; account disable and session
revocation timing; retention; immutable privacy-minimal audit references;
idempotency; optimistic concurrency; safe retry/resume; concealed 404 behavior; and
integration tests.

`security.user.manage` must not independently authorize employee termination.
Return the allowed actions and approval/audit evidence from the server. Publish the
contract in the frozen OpenAPI baseline before frontend activation.

The response must include server states and allowed actions, reason options,
effective termination instant, required/completed document and asset checklists,
open-request blockers, approval status, retention effects, and an immutable audit
reference. Do not make the browser infer blockers or transitions.

Provide one server-owned orchestration endpoint (or a resumable server workflow)
instead of requiring the browser to chain employee status, account disable, session
revocation, request closure, and asset/document calls. Require an idempotency key
and optimistic version, reject duplicate/stale submissions safely, and return the
authoritative resulting state.

Define future-dated scheduling and immediate revocation. Account access and active
sessions must change according to server time and policy; browser timers are never
authoritative. Return unresolved blockers and the irreversible-action confirmation
summary from the server.

Preserve the employee record, employment history, related authorized history, and
an immutable termination timeline. Define retention, archival, legal-hold,
anonymization, and deletion behavior only through the approved P0D-012/legal policy;
the frontend must not choose a retention period or destructively delete history.
