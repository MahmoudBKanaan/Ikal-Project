# IFM-BE-022: User access removal and session control

Status: BLOCKED  
Frontend flag: `usersManagement`

## Verified existing behavior

- Reactivation exists through `PATCH /api/v1/security/users/{userId}` with status
  `ACTIVE`.
- `GET /api/v1/auth/session` exposes the current user's effective permissions and
  resolved scopes without credential material.
- Disable blocks self-disable and revokes all active refresh tokens for the target.

No duplicate tickets are created for those implemented capabilities.

## Missing public contracts

Add server-authorized and audited endpoints for:

1. removing one or more role assignments;
2. removing one or more access-scope assignments;
3. revoking another user's active sessions after privilege changes without disabling
   the account;
4. listing only the minimum current/target session metadata if product and privacy
   approve session visibility.

Role/scope removal service methods exist internally but are not exposed by an
approved controller/OpenAPI contract.

## Mandatory safety policy

The backend—not the browser—must atomically prevent removal or disablement that would
leave the company without its minimum critical administrator. It must also prevent
self-lockout for disable, critical role removal and critical scope removal, including
concurrent requests. Return stable `409/422` errors and an auditable result without
revealing inaccessible users or assignments.

Every access change must define when existing access tokens/refresh tokens become
invalid and how the affected session obtains fresh effective permissions/scopes.
Publish operations, permission codes, idempotency/version rules and integration tests
in the frozen OpenAPI baseline.
