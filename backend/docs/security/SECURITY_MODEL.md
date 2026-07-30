# Security Model

Production operation, monitoring, response, and recovery procedures are defined in
[Security Operations](SECURITY_OPERATIONS.md).

## Authentication

The backend uses OAuth2/OIDC JWT bearer tokens through Spring Security Resource Server.

The complete authentication-flow contract is documented in
[Authentication](AUTHENTICATION.md).

The authentication provider is external. The backend maps the JWT subject to an internal `AppUser` and resolves effective permissions and access scopes.

JWT validation must require:

- A trusted issuer configured through `spring.security.oauth2.resourceserver.jwt.issuer-uri`
- The Ikal API audience configured through `ikal.api.audience`
- Standard token validity checks such as expiration and not-before time

Tokens issued for another API must be rejected even when they come from the trusted issuer.

## Authorization

Authorization is permission and scope based.

### Mandatory service rule

**Services must enforce permissions and scope.**

Protected operations are authorized in **services** (SKB §13.2): enforce permissions through `PermissionService` and enforce scope through access policy / `RequiredScope`. Controllers authenticate and validate input; they do not replace service-layer permission and scope checks.

Every protected operation must check:

- Authentication
- Permission code
- Required scope
- Object ownership
- Object state
- Field-level access where applicable
- Audit requirements

## Current User

The current user context contains:

- User ID
- Ikal company ID
- Identity provider subject
- Effective permission codes
- Resolved scopes

The current user context is internal infrastructure and must not be trusted from request payloads.

## Permissions

Permission codes use domain/resource/action naming.

Examples:

- `orders.order.read`
- `orders.order.create`
- `payroll.run.approve`
- `accounting.journal.post`
- `security.user.manage`

## Scopes

Supported scope types:

- `IKAL_COMPANY`
- `LEGAL_ENTITY`
- `BRAND`
- `OUTLET`
- `KITCHEN`
- `DEPARTMENT`
- `SALES_CHANNEL`

## CEO Policy

CEO users may access consolidated business views across Ikal, but all privileged access remains auditable.

## System Admin Policy

System admins can manage technical/security configuration. They must not automatically receive financial approval permissions unless those permissions are explicitly assigned.

## Sensitive Data

Sensitive data includes:

- Payroll and salary data
- Customer personal data
- Employee personal data
- Financial approvals and journal posting
- ZATCA credentials and submissions
- Social account token references
- Biometric device registration and attendance events

Sensitive reads and exports require explicit permissions and audit logging.

## Secrets

Secrets must not be committed to the repository.

Store only secret references in database records. Hosted environments should use a secrets manager and encryption service.
