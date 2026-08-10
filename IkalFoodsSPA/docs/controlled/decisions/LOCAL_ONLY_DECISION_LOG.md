# Local-Only Decision Log

- Record ID: LOCAL-DECISIONS-001
- Status: Controlled / Active
- Action: A-011
- Scope: Development-profile assumptions only
- Owner: Frontend Lead and Backend/API Owner

This log captures unresolved or provisional local-development choices. Entries do not authorize production behavior, providers, security posture, legal compliance, capacity, availability, or go-live.

## Status values

`Open`, `Proposed`, `Accepted for local dev`, `Rejected`, `Superseded`, or `Resolved by controlled decision`.

## Decision register

| Local ID | Topic | Assumption/options | Current local decision | Owner | Status | Evidence/reference | Review trigger |
|---|---|---|---|---|---|---|---|
| LD-001 | Backend/API port | Default 8080; coordinated alternative 18081 | 8080 | Backend/API Owner | Accepted for local dev | Port register and runbook | Port conflict or profile change |
| LD-002 | SPA dev-server ports | Public 6001; IFM 6002 | Public 6001; IFM 6002, both strict | Frontend Lead | Accepted for local dev | Port register and runbook | Port conflict or scaffold change |
| LD-003 | Database and infrastructure ports | Dev PostgreSQL 5433; Redis 6380; conditional object storage 10000/10001 | 5433 / 6380 / conditional 10000-10001 | Backend/API Owner | Accepted for local dev | Dev compose and port register | Compose/profile change |
| LD-004 | Contact anti-abuse adapter/test mode | TBD | TBD | Backend/API Owner / Security Owner | Open | Dev-profile design | Before PUB-06 E2E |
| LD-005 | CV object-storage emulator/adapter | Repository MinIO profile plus explicit dev SDK adapter | Use MinIO for private PUT/GET signing and HEAD metadata verification | Platform Owner | Resolved by controlled decision | `INFRA-001`; backend compile and live initializer evidence | Adapter or upload-contract change |
| LD-006 | CV scanner emulator/adapter and statuses | Domain supports PENDING, CLEAN, INFECTED, and FAILED | Use profile-guarded deterministic in-process adapter with AUTO filename markers | Platform/Security Owner | Resolved by controlled decision | `INFRA-002`; backend compile evidence | Scanner contract/profile change |
| LD-007 | Fake seed-data set and reset mechanism | TBD | TBD | Backend/API Owner / QA Lead | Open | Seed/reset scripts | Before route acceptance |
| LD-008 | Home banner local projection | Page block or approved dev projection | TBD | Backend/API Owner / Product Owner | Open | Route contract | Before PUB-01 readiness |
| LD-009 | FAQ local projection | Page FAQ block or dedicated projection | TBD | Backend/API Owner | Open | Route contract | Before PUB-16 readiness |
| LD-010 | Cookie-consent feature switch | Disabled unless dev profile records a need | Disabled | Product Owner / Frontend Lead | Accepted for local dev | Dev-profile config | Analytics/consent decision changes |
| LD-011 | IFM local inclusion | Start only when content creation/publication is required | Conditional | Content/Backend Owner | Accepted for local dev | Local runbook | Seed/publishing workflow changes |
| LD-012 | Backend compose/profile selection | Repository alternatives reviewed | `backend/docker-compose.yml` with `object-storage` profile is authoritative; ephemeral stack retired | Backend/API Owner | Resolved by controlled decision | `INFRA-001` and workspace runbook | Compose/profile change |
| LD-013 | Public SPA Node/package-manager pin | Align with IFM Node 24.14.0 / pnpm 11.9.0 unless a different supported pin is justified | TBD | Frontend Lead | Open | Public SPA scaffold | Before package install |
| LD-014 | Workstation Java/Node selection | Java PATH currently differs from Java 21; Node PATH differs from Node 24.14.0 | TBD | Development Environment Owner | Open | `TOOLCHAIN-001` | Before clean-clone evidence |
| LD-015 | Public SPA CORS runtime origin | Dev YAML lists localhost and 127.0.0.1 origins on 6001 | Restart with documented origins and reverify | Backend/API Owner | Configuration updated; runtime verification pending | `PUBLIC-API-001` | Before browser API integration |
| LD-016 | Public OpenAPI generation | Anonymous public group is configured but live URL returns HTTP 500 | Diagnose/fix generation and record operation IDs/checksum | Backend/API Owner | Open / blocker | `PUBLIC-API-001` | Before generated client/contract freeze |
| LD-017 | Canonical public page slugs | Current dev data uses dev-home and draft dev-about; other retained pages absent | Freeze slug mapping or add type-based projection | Product/Content/Backend Owners | Open / blocker | `PUBLIC-API-001` | Before page-route readiness |
| LD-023 | Local email sink | Public Contact and Job Application submission do not invoke an email gateway; status email is a later database-outbox concern | Do not start a mail sink for retained Public SPA acceptance | Backend/API Owner | Resolved by controlled decision / Not Applicable | `INFRA-002` | Tested workflow begins emitting SMTP/email |
| LD-024 | Local queue or broker | Spring application events are in-process; outbox/inbox state is PostgreSQL-backed; no dispatcher requires Kafka/RabbitMQ | Do not add queue infrastructure | Backend/API Owner | Resolved by controlled decision / Not Applicable | `INFRA-002` | Dev profile adds external dispatcher dependency |
| LD-025 | Stable dependency hostnames | Host uses localhost published ports; containers use stable Docker DNS on `ikal-local` | Freeze host/container mapping in templates and runbook | Platform Owner | Accepted for local dev | `INFRA-002` | Compose topology changes |
| LD-026 | Local credentials | Examples contain conspicuously fake defaults; developer overrides remain ignored | No production/provider secret may enter templates or Git | Security Owner | Accepted for local dev | `.gitignore`, env templates, `INFRA-002` | Credential-handling change |
| LD-027 | Health applicability | Database, cache, storage, and scanner are active; queue and mail are Not Applicable | Use Compose checks plus Spring `db`, `redis`, `devObjectStorage`, and `devScanner` contributors | Platform Owner | Resolved by controlled decision | `INFRA-003` | Dependency applicability changes |
| LD-028 | Infrastructure lifecycle commands | Start, stop-preserving-data, and confirmed destroy/recreate must be distinct | Use the three controlled PowerShell scripts | Platform Owner | Accepted for local dev | `INFRA-003` | Compose lifecycle changes |
| LD-018 | Public FAQ projection | Active FAQ table rows exist but no public endpoint/page projection exposes them | Add dedicated projection or approved Page FAQ blocks | Backend/API Owner | Open / blocker | `PUBLIC-API-001` | Before PUB-16 readiness |
| LD-019 | Contact topic contract | Backend has optional free-text subject and no topic values | Approve subject-label mapping or add backend enum | Product/Backend Owners | Open / blocker | `PUBLIC-WRITE-001` | Before PUB-06 readiness |
| LD-020 | Contact privacy notice type | Legal enum has applicant/customer/employee notices but no Contact notice | Add explicit type or approve a legally valid alternative without silent aliasing | Legal/Backend Owners | Open / blocker | `PUBLIC-WRITE-001` | Before Contact consent copy |
| LD-021 | Public CV scan-status projection | No anonymous status endpoint exists | Add safe status operation or approved completion/polling design | Backend/API Owner | Open / blocker | `PUBLIC-WRITE-001` | Before PUB-09 E2E |
| LD-022 | CV requiredness | Backend allows application with null cvFileId; retained KB flow expects CV upload | Align backend schema or approve explicit optional-CV decision | Product/Backend Owners | Open / blocker | `CONTRACT-NOTE-001` | Before PUB-09 form schema freeze |

## Entry rules

- Record the exact config/file/command when a decision is accepted.
- Do not place passwords, tokens, secrets, signed URLs, or PII in this log.
- Link material route, contract, privacy, security, or scope changes to the main ADR/change-control process.
- Re-open local decisions when the dev profile, dependency version, contract, seed schema, or feature-switch behavior changes.
