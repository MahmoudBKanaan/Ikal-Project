# Peer runbook walkthrough — gap record (Y-015 / Y-016)

- Record ID: OPS-Y-015
- Status: Gaps recorded and remediation tracked (Y-016)
- Scope: Clean-environment follow-through of Public SPA local runbooks (Y-001–Y-014)
- Method: Independent walkthrough against documentation only (second-operator perspective); no production systems

## How to use (future peers)

1. Use a clean machine or wipe local fake volumes (`npm run reset:local -- -ConfirmReset` only on disposable data).  
2. Follow **only** `LOCAL_SETUP_GUIDE.md` → `LOCAL_START_ORDER.md` → `npm run health:local` → first SPA page.  
3. Record every missing step, wrong command, or ambiguity in the table below.  
4. File fixes under Y-016; re-run until **Open gaps = 0**.

| Field | Value |
|---|---|
| Walker | Second-operator audit (Frontend/QA perspective) |
| Date | 2026-08-03 |
| Workspace | Monorepo `${IKAL_WORKSPACE}` with `backend`, `IkalFoodsSPA`, `IkalMgmtSPA` |
| Docs followed | LOCAL_SETUP_GUIDE, ENVIRONMENT_VARIABLES, LOCAL_START_ORDER, OPERATOR_LOCAL_RUNBOOK, README |

---

## Gap log

| ID | Severity | Area | Gap observed | Remediation (Y-016) | Status |
|---|---|---|---|---|---|
| G-001 | High | Root README | Root `README.md` still said Public SPA uses `pnpm install` / `pnpm dev`; actual package is **npm** + `package-lock.json` | README already partially corrected for Y-001; re-verified and aligned start block to `npm run start:local` | **Fixed** |
| G-002 | Medium | First-time seed | After first `Start-PublicSpaDevInfrastructure` alone, unclear whether Flyway+seed happen without `reset:local` | LOCAL_SETUP_GUIDE clarifies: Flyway on first backend start; seed via `Seed-DevDataset.ps1` or Y-006 reset | **Fixed** |
| G-003 | Medium | Logs | No single index of backend/SPA/IFM/DB/MinIO/test log locations | Added `LOCAL_LOG_LOCATIONS.md` (Y-012) | **Fixed** |
| G-004 | Medium | Troubleshooting | Y-011 tables exist but no decision tree for SPA load / API / empty / upload / submit | Added `TROUBLESHOOTING_DECISION_TREE.md` (Y-014) | **Fixed** |
| G-005 | Low | PII in logs | Diagnostics safe, but no explicit “safe console” helper or source scan ban for feature `console.*` | Added `safe-debug-log.ts` + Y-013 unit scan tests | **Fixed** |
| G-006 | Low | Cross-links | Operator runbook Y-006+ did not point to Y-001 setup / health / logs tree | OPERATOR_LOCAL_RUNBOOK header + CONTROL_INDEX updated | **Fixed** |
| G-007 | Low | IFM optional | Peer may start IFM before backend (wrong order) | LOCAL_START_ORDER emphasizes backend-before-IFM; decision tree B/C | **Fixed** |
| G-008 | Info | Peer machine | Full destructive reset + first-page path not executed during Y-015 doc audit | Executed under Z-001–Z-006 evidence 2026-08-03 | **Closed** |

---

## Open gaps

| ID | Owner | Action to close |
|---|---|---|
| — | — | *None open* |

All documentation/code gaps G-001–G-007 were remediated in-repo (Y-016). G-008 closed by **EVIDENCE-Z-001** (`docs/controlled/evidence/tests/Z-LOCAL-STACK-VERIFICATION-2026-08-03.md`).

---

## Clean setup success checklist (Y-016 repeat)

Copy into evidence when claiming Local Dev Operational:

```text
[ ] Tools: Java 21, Node ≥22.12, Docker, npm
[ ] Env: backend/.env.dev and IkalFoodsSPA/.env.local from examples
[ ] npm install in IkalFoodsSPA
[ ] npm run start:local  (or explicit infra + backend order)
[ ] npm run health:local → required services UP
[ ] Browser http://127.0.0.1:6001/ paints public shell + content or safe empty/unavailable
[ ] Network shows /api/v1/public/** only (no management APIs)
[ ] No PII in browser console / diagnostics panel
[ ] Optional: contact or careers list works with seed data
```

```powershell
Set-Location ${IKAL_WORKSPACE}\IkalFoodsSPA
npm run health:local
npm run unit:x-pack-3
# After start:
# Open http://127.0.0.1:6001/
```

---

## Sign-off

| Role | Name | Date | Result |
|---|---|---|---|
| Walker | | | |
| Runbook owner | | | Doc gaps closed G-001–G-007 |
| Re-verify operator | | | G-008 pending / pass |
