# Ikal Project

Ikal is a centralized digital ecosystem for operating multiple food brands through a
Spring Boot backend, a public website, a management portal, and a mobile ordering
application. The platform provides shared Arabic/English contracts for menus, ordering,
payments, content, recruitment, HR, customer service, security, and business operations.

## Repository structure

| Path                            | Component                                   | Current state                                       |
| ------------------------------- | ------------------------------------------- | --------------------------------------------------- |
| `backend/`                      | Java 21 / Spring Boot operations server     | Buildable application                               |
| `IkalFoodsSPA/`                 | Public Ikal Foods SPA                       | Product/design source; application scaffold pending |
| `IkalMgmtSPA/`                  | React/Vite internal management SPA          | Buildable application                               |
| `LugmaMobileApp/`               | Luqma customer ordering application         | Product/design source; application scaffold pending |
| `Project Knowledge Base KB.txt` | Authoritative implementation knowledge base | Active source of truth                              |

The backend remains the system of record. Client applications must not own final
authorization, prices, discounts, tax, payment state, order state, eligibility, or other
business truth.

## Local backend verification

The complete local backend pipeline requires Docker Desktop:

```powershell
cd backend
.\scripts\full-local-check.ps1
```

If PostgreSQL port `5432` is occupied, select another host port:

```powershell
$env:DB_PORT = "55432"
.\scripts\full-local-check.ps1
```

## Continuous integration

The single project workflow is `.github/workflows/ci.yml`. It validates the monorepo
layout; runs backend clean verification, Flyway validation, dependency scanning,
test-report publication, packaging, and container-image validation; and runs Management
SPA formatting, linting, type checking, architecture boundaries, localization, unit
tests, production build, bundle checks, API compatibility checks, dependency auditing,
and browser end-to-end tests.

Additional frontend jobs should be added to the same workflow when their application
manifests and source scaffolds are introduced. Every frontend API client must be
generated from or verified against the backend OpenAPI contract.

Production deployment is intentionally not automatic. Release candidates require
staging validation, immutable artifact provenance, and protected manual approval as
defined by the knowledge base.
