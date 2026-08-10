# IFM-BE-021: Users management projection completion

Status: PARTIAL / activation dependency  
Frontend flag: `usersManagement`

Freeze the implemented Users operations in staging OpenAPI and confirm whether the
list projection should return role/scope summaries, last login and privacy-minimal
contact values instead of raw identity records. Specify pagination, search/filter
allowlists, company/scope filtering and safe concealed-resource behavior.

Do not activate the frontend route until current-session effective permissions and
resolved scopes are available and tested. Enable/reactivate, role removal, scope
removal and session revocation remain separate missing contracts; the frontend must
not infer them.

The projection must also define:

- bounded server pagination, search and filter allowlists;
- role and scope summaries suitable for the directory without exposing unrelated
  assignments;
- last-login semantics, timezone and whether it is safe to expose;
- whether provisioning creates credentials directly or a distinct invitation
  lifecycle is required;
- a target-user effective-access projection that separately identifies direct,
  role-derived and scope-derived access, if product/security approve the preview;
- optimistic versioning for user updates and privilege assignments.
