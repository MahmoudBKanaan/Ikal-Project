# Non-Negotiable Rules

1. Frontends never own business logic.
2. Important entities include legal entity and brand context.
3. Object-level authorization is enforced for every read/write.
3a. **Services must enforce permissions and scope.** Protected operations use `PermissionService` / `RequiredScope` in services (not controllers alone).
3b. **Repositories are internal only.** Persistence repositories are for services; not controllers or public API clients.
3c. **Entities must never be exposed directly in API responses.** Controllers return DTOs in `ApiResponse`, never JPA `@Entity` types.
4. Sensitive actions create audit events.
5. Financial records are immutable after posting.
6. Inventory, wallet, and loyalty balances are ledger-based.
7. Payroll locks after approval.
8. ZATCA submissions are stored and traceable.
9. Tokens and secrets are never stored as plain text.
10. Integration events support idempotency.
11. Platform orders store raw payloads before processing.
12. Every API has OpenAPI documentation.
13. Request DTOs are validated.
14. High-risk endpoints are tested for permission failure.
15. Production secrets are never committed.

