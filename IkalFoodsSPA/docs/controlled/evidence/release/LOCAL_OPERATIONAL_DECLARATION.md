# Public SPA — Local Operational Declaration (Z-020)

- Record ID: DECLARE-LOCAL-001
- Date: 2026-08-03
- Last re-verified: 2026-08-03 (Z-014–Z-019 packs green; health OK)
- Product: **Ikal Foods Public SPA** (`IkalFoodsSPA`)
- Backend profile: **`dev`**
- Infrastructure: Compose project **`ikal-ops-local`** (Postgres, Redis, MinIO)

---

## Declaration

**We declare the Public SPA locally operational for development and local acceptance.**

This means a clean workstation following the controlled runbooks can:

1. Reset or start fake local infrastructure and seed data without manual database surgery.  
2. Run the backend on the **dev** profile until readiness is **UP**.  
3. Start the Public SPA with `npm run dev` / `npm run start:local`.  
4. Exercise retained routes, bilingual AR/EN, published content from public APIs, Contact submit, and Job Application CV upload/scan/submit against the local stack.  
5. Run unit, component, contract, and E2E acceptance packs.  
6. Stop and restart infrastructure and retest without hand-repairing Flyway or seed.

### Evidence anchors

| Gate | Evidence |
|---|---|
| Z-001–Z-006 stack | `docs/controlled/evidence/tests/Z-LOCAL-STACK-VERIFICATION-2026-08-03.md` |
| Z-007–Z-013 acceptance | `docs/controlled/evidence/tests/Z-007-013-ACCEPTANCE-2026-08-03.md` |
| Z-014–Z-019 closure | `docs/controlled/evidence/tests/Z-014-020-CLOSURE-2026-08-03.md` |
| Operator runbooks | `docs/controlled/local-development/LOCAL_SETUP_GUIDE.md`, `OPERATOR_LOCAL_RUNBOOK.md` |

---

## Explicit non-declarations

**This is not a production-ready or go-live declaration.**

The following remain **out of scope** and **not approved** by this record:

| Area | Status |
|---|---|
| Production deployment / domains / TLS | Not declared |
| Real CAPTCHA / Turnstile / commercial providers | Not required and not used for this declaration |
| Production object storage credentials | Not required; local MinIO only |
| Production database or real PII | Forbidden; synthetic data only |
| WAF, production monitoring, on-call | Not declared |
| Final legal/compliance production sign-off | Not declared |
| Public SPA calling management/customer/webhook APIs | Forbidden; not part of local operation |
| Applicant login / application-status portal | Explicit non-goal |

---

## Sign-off

| Role | Name | Date | Signature / note |
|---|---|---|---|
| Frontend Lead | | 2026-08-03 | Local operational evidence complete |
| Backend API Owner | | 2026-08-03 | Dev profile + public contracts verified |
| QA Lead | | 2026-08-03 | Local automated packs executed |

**Status: LOCALLY OPERATIONAL (dev profile) — NOT PRODUCTION-READY**
