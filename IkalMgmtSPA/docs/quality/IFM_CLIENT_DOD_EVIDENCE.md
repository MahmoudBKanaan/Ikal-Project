# IFM Client Definition of Done evidence

Knowledge Base v3.1 §54, §62 and §64: a screen is complete only when real-backend
E2E in Arabic and English passes. Isolated Vitest and synthetic Playwright chrome
tests are not that evidence.

| Suite                   | Command                   | Report / artifact                    | Satisfies Client DoD?                         |
| ----------------------- | ------------------------- | ------------------------------------ | --------------------------------------------- |
| Vitest unit/component   | `pnpm test`               | coverage                             | No                                            |
| Synthetic Playwright    | `pnpm test:e2e:synthetic` | `ifm-synthetic-playwright-report`    | **No**                                        |
| Synthetic a11y          | `pnpm test:e2e:a11y`      | same synthetic report                | **No**                                        |
| Real-backend Playwright | `pnpm test:e2e:real`      | `ifm-real-backend-playwright-report` | Eligible only for screens the report executed |

Machine-readable classification (regenerated from this commit):

- [contracts/reports/ifm-dod-evidence.json](../../../contracts/reports/ifm-dod-evidence.json)
- [contracts/reports/ifm-dod-evidence.md](../../../contracts/reports/ifm-dod-evidence.md)

`clientDodSatisfied` is forced `false` in that report. Mapping an `e2e-real` file is
`real-backend-mapped`, not a pass. Traceability CI fails if an `IFM-E2E-*` path points
at `IkalMgmtSPA/e2e/` or if `clientDodSatisfied` is set true in YAML.

Ambiguous `pnpm test:e2e` is rejected so a synthetic command cannot be mistaken for
integrated E2E.

The historical launch-gate table in
[MVP_DEFINITION_OF_DONE.md](MVP_DEFINITION_OF_DONE.md) uses the same rule: no DONE-*
row may be marked complete from a synthetic suite.
