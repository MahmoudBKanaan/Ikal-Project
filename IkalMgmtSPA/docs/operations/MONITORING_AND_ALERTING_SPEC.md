# IFM monitoring dashboards and alerts

Status: **specification defined; provider and thresholds not approved**

All telemetry is aggregate and allowlisted. It must not contain passwords, OTPs,
tokens, signed URLs, addresses, complaint/CV/employee/applicant content, raw request
payloads, query strings, or sensitive identifiers.

| Dashboard panel        | Source metric/signal                                          | Dimensions allowed                                                   | Alert intent                                         |
| ---------------------- | ------------------------------------------------------------- | -------------------------------------------------------------------- | ---------------------------------------------------- |
| Frontend error rate    | privacy-safe handled/unhandled error count and route class    | environment, release, safe route name, outcome                       | sustained release/environment regression             |
| Login/refresh failures | `auth.login.duration`, `auth.session_refresh.duration`        | environment, release, outcome, HTTP status class                     | authentication outage or refresh storm               |
| API latency/errors     | `api.request.duration`                                        | environment, release, approved operation class, outcome/status class | elevated latency or server/integration failures      |
| Route performance      | `route.render.duration`                                       | environment, release, safe route name                                | route-budget regression                              |
| Upload failures        | `file.upload.failure`                                         | environment, release, approved stage/outcome                         | signing, storage, completion or scan-provider outage |
| Order-board freshness  | `orders.board_refresh.duration` plus server freshness signal  | environment, release, scope type only                                | stale operational board or refresh failure           |
| Deployment health      | release/build identity, health classification, rollback state | environment, release, rollout slot/cohort                            | unhealthy candidate or post-deploy regression        |

Exact thresholds, evaluation windows, paging severity, quiet hours, escalation targets,
data retention, monitoring provider and dashboard URLs require P0D-015/P0D-016
approval. Until then, no production SDK or destination is authorized.

Each alert must link a safe release/environment summary and the relevant runbook.
Correlation/request IDs may be used for an individual support investigation only when
validated and must not become high-cardinality metric labels.
