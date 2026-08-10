# QA-003–007 Evidence Audit

Date: 2026-07-30  
Accountable role: Performance/resilience QA lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Execution constraint: No tests, benchmarks, browsers, scans, builds, or staging calls
were run at the user's direction.

| Task   | Status  | Source evidence                                                                                                                                                                     | Missing completion evidence                                                                                                                                                                                                                                                        |
| ------ | ------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| QA-003 | BLOCKED | Bundle-size scripts and operational metric names exist                                                                                                                              | Approved numeric route budgets for initial load and interaction latency, representative table/chart dataset sizes, measurement devices/network, tooling, percentile/sample rules, CI thresholds, route owners, and captured baselines                                              |
| QA-004 | BLOCKED | Transport/component specifications represent offline, timeout, integration-error, stale/conflict, cancellation, and direct refresh states                                           | Executed browser/network shaping for slow/offline/timeout, actual provider failures, stale server data and enabled-route refresh across critical workflows, recovery assertions, and immutable reports                                                                             |
| QA-005 | BLOCKED | Some adapters enforce bounded page sizes and some feature models use pagination                                                                                                     | BKG-026 completion, bounded server contracts for all six named datasets, approved representative maximum sizes, seeded privacy-safe data, table/card performance and memory measurements, pagination/filter correctness, and executed reports                                      |
| QA-006 | BLOCKED | Playwright defines desktop and mobile Chromium projects                                                                                                                             | P0D-003 approved Chrome/Edge/Safari/Firefox versions, corresponding browser projects and infrastructure, approved OS/device matrix, all critical-flow execution, exceptions, and immutable reports                                                                                 |
| QA-007 | BLOCKED | Sensitive feature policies prohibit persistent caches/logging/analytics; several browser specifications inspect URLs plus local/session storage; cache cleanup specifications exist | Enabled-route inspection of history, URL/query, local/session storage, IndexedDB, service-worker/Cache Storage, console, request payload/query, analytics and crash/error monitoring; logout/scope/revocation cleanup; signed URL/file checks; executed reports and privacy review |

## Required QA-003 budget record

The owner must approve numbers rather than infer them. For every enabled route, record:

| Measurement          | Required policy fields                                                                                |
| -------------------- | ----------------------------------------------------------------------------------------------------- |
| Initial load         | device class, network profile, cold/warm cache, transfer and parsed size, LCP/route-ready threshold   |
| Interaction latency  | named interaction, dataset size, INP or measured latency percentile, sample count                     |
| Table/card rendering | row/page maximum, columns/card fields, initial render and filter/sort/page thresholds, memory ceiling |
| Chart rendering      | series/point maximum, initial/update thresholds, textual/table alternative cost                       |

## Completion rules

- Bundle size is not a substitute for route runtime performance.
- Rendering a client-sliced large array does not prove bounded backend behavior.
- Chromium desktop/mobile does not satisfy an enterprise cross-browser matrix.
- Declared privacy constants are not evidence that runtime data never entered a
  browser surface or third-party SDK.
- Disabled-route storage checks do not satisfy enabled sensitive-flow inspection.
- Attach immutable reports with frontend/backend versions, environment, browser/OS,
  device/network profiles, dataset provenance, findings/exceptions, owners, deadlines,
  and named review before marking any row `DONE`.
