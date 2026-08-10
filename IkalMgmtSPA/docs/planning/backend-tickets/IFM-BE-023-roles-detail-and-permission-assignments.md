# IFM-BE-023: Roles detail and permission assignments

Status: PARTIAL / activation dependency  
Frontend flag: `rolesManagement`

Freeze the implemented role and permission-catalogue operations in staging OpenAPI.
Add a permission-filtered role detail projection with assigned permission IDs/codes,
assigned-user count and supported scope type. Define assign/remove permission,
duplicate and impact-preview operations only if product/security approve them.

Specify optimistic versioning, high-risk permission classification, confirmation,
last-critical-admin safeguards, session/permission refresh behavior, audit,
pagination/search, safe `403/404`, and stable `409/422` errors. Do not activate the
frontend editor until session effective permissions and resolved scopes are tested.

The impact projection must identify affected users and scopes without exposing
inaccessible identities. It must also define how active sessions receive refreshed
permissions or are revoked after assignment, removal, lifecycle or high-risk role
changes. High-risk classification and separation-of-duties conflicts must be
server-owned; the frontend's current list is only the approved baseline.
