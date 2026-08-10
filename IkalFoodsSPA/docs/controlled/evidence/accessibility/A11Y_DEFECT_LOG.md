# Accessibility and visual hierarchy defect log (W-016)

- Record ID: A11Y-DEFECT-LOG
- Scope: Public SPA local development only
- Gate: **No open critical or serious** items before Local Dev Operational

## How to use

1. After `npm run e2e -- e2e/sr-smoke.spec.ts` and `npm run accessibility`, file any remaining issues here.
2. Severity: **critical** | **serious** | **moderate** | **minor** (axe impact or manual SR/visual judgment).
3. Close items with PR/commit reference and re-run the failing suite.
4. Local completion requires the **Open critical/serious** table to be empty.

## Open critical / serious

| ID | Severity | Source | Surface | Description | Owner | Opened |
|---|---|---|---|---|---|---|
| — | — | — | — | *None open* | — | — |

## Resolved (recent)

| ID | Severity | Source | Resolution | Date |
|---|---|---|---|---|
| QLM-001 | critical | Runtime | `QueryLifecycleManager` moved under router (`RootShell`) so `/__design-system` and public shell mount | 2026-08-02 |
| H1-001 | serious | W-008 | Design-system legal sample uses `titleHeadingLevel="h2"` | 2026-08-02 |
| TT-001 | serious | W-003 | Form error summary links meet 44px min-height | 2026-08-02 |
| OV-001 | serious | W-002 | Design-system token grid / overflow clip at 360px | 2026-08-02 |

## Moderate / minor backlog (non-blocking for local gate)

| ID | Severity | Description | Owner |
|---|---|---|---|
| — | — | *None tracked* | — |
