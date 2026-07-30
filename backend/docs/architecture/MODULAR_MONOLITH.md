# Modular Monolith Architecture

## Decision

Ikal Operations Management is implemented as a Spring Boot modular monolith.

The backend is one deployable application with clear internal module boundaries. Each module owns its domain model, service layer, repositories, API controllers, DTOs, mappers, events, migrations, tests, and documentation.

## Why Modular Monolith

The system covers many operational domains: security, organization, products, menus, orders, kitchen, inventory, purchasing, accounting, VAT, ZATCA, HR, payroll, CRM, loyalty, wallet, coupons, complaints, marketing, social, analytics, integrations, files, and notifications.

A modular monolith is the correct starting architecture because it provides:

- One deployable unit during early product development.
- Strong transactional consistency with PostgreSQL.
- Lower operational complexity than microservices.
- Clear boundaries that can later support extraction if a module truly needs independent scaling.
- A single security, audit, and access policy model.

## Module Boundary Rules

Each module must follow:

```text
domain/
repository/
service/
api/
dto/
mapper/
event/
```

Rules:

### Mandatory controller–repository rule

**Controllers must not call repositories directly.**

Call chain:

```text
api (controller) → service → repository / domain
```

- Controllers validate HTTP/DTO input, call services, return `ApiResponse`.
- Controllers never inject or invoke Spring Data / module repositories.
- **Services must enforce permissions and scope.** Use `PermissionService` / `RequiredScope` on protected operations, plus state transitions, audit, and business rules.
- **Repositories are internal only.** They expose scope-safe queries used only from services—not from controllers or public API surfaces.
- DTOs are the only API input/output models.
- **Entities must never be exposed directly in API responses.** Map domain entities to response DTOs; never return `@Entity` types from controllers.
- Events represent important lifecycle changes.
- Tests are required for domain behavior, services, controllers, repositories, mappers, and access policy.

See [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Controllers must not call repositories directly and [`API_STANDARDS.md`](../api/API_STANDARDS.md).

## Cross-Module Interaction

Modules should interact through:

- Application services for synchronous use cases.
- Domain/application events for lifecycle notifications.
- Outbox records for reliable integration boundaries.

Modules must not bypass each other's services to mutate internal state.

## Transaction Boundaries

Transactions should live at service level.

Examples:

- Completing an order creates status history, emits inventory/accounting events, and creates kitchen lifecycle effects.
- Approving waste creates a stock movement and audit event.
- Posting a journal entry locks the record and creates audit evidence.

## Migration Path

The modular monolith must preserve clean module boundaries so future extraction is possible. Extraction is not a goal during MVP development. Extraction can only be considered when there is a proven operational need and stable module contracts.
