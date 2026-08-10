# IFM operator guides

Status: **draft**

## Administrator

Provision only INTERNAL users through approved APIs. Assign the minimum role and exact
scope, review effective access, protect the last critical administrator, and confirm
session refresh/revocation after access changes.

## Roles and scopes

Permissions—not role names—authorize actions. Company, legal entity, brand, outlet and
kitchen scopes are distinct. Never infer access from the currently selected UI scope;
backend authorization is final.

## Content

Author Arabic and English fields, use private scanned assets, preview through the
protected contract, and publish only after explicit confirmation. Drafts must never be
anonymous public content.

## Menu and orders

Use exact decimal values supplied by the backend. Confirm price/lifecycle changes.
Display only server-authorized order actions and reload after conflicts; never invent
transitions or final totals.

## Recruitment and HR

Keep list projections minimal, open sensitive details only when required, and request
short-lived downloads on demand. Hire/termination actions require server-owned
workflows, approvals, audit and recovery.

## Audit and security

Audit events are append-only. Security resolution does not mutate original evidence.
Use masked details and safe request/correlation IDs; exports require explicit bounded,
audited contracts.

## Support

Follow `docs/operations/SUPPORT_PROCEDURE.md`. Ask only for environment, release, time,
safe action and validated request/correlation ID. Never request secrets or unnecessary
PII.
