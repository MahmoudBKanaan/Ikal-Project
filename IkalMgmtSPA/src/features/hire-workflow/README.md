# Onboarding

IFM-34 is hosted entirely under `/hr/onboarding`:

- `/hr/onboarding` is the scoped queue.
- `/hr/onboarding/new` creates a manual or application-linked case.
- `/hr/onboarding/:onboardingId` is the UUID-only concealed detail route.

The server response owns checklist state, checklist ownership, and `allowedActions`.
The client never infers a transition from status. It intersects a returned action
with the relevant effective permission before rendering or executing it.

Application-linked cases must execute `acceptOnboardingApplication` before they can
start. Employee identity, assignment, account, roles, exact access scopes, and
document metadata are submitted to `orchestrateOnboardingEmployee`. Partial results
remain attached to the same employee and expose every completed, compensated,
failed, or blocked step.

Each case/action keeps one idempotency key until authoritative success. Recovery
reuses the existing employee, assignment, email account, role/scope assignments,
and employee-document file IDs. The browser does not attempt rollback, invent
completion, or automatically retry a mutation.

Queue/detail data and creation drafts are non-persistent. Route exit, logout,
permission loss, and scope changes cancel requests and clear sensitive onboarding
state. Applicant and employee details are prohibited from URLs other than opaque
UUIDs, persistent storage, logs, analytics, screenshots, and real-data fixtures.
