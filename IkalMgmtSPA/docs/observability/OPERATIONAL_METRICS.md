# IFM operational metrics

These metrics diagnose service health. They are not user-behavior analytics and do not
create business or security audit evidence.

| Metric                          | Unit         | Trigger                                              | Allowed dimensions                                    |
| ------------------------------- | ------------ | ---------------------------------------------------- | ----------------------------------------------------- |
| `auth.login.duration`           | milliseconds | One completed login attempt                          | outcome, environment, release                         |
| `auth.session_refresh.duration` | milliseconds | One completed refresh attempt                        | outcome, environment, release                         |
| `api.request.duration`          | milliseconds | One completed API attempt                            | outcome, status class, environment, release           |
| `file.upload.failure`           | count        | Upload request, transfer, completion or scan failure | outcome=`failure`, status class, environment, release |
| `orders.board_refresh.duration` | milliseconds | One server order-board refresh                       | outcome, status class, environment, release           |
| `route.render.duration`         | milliseconds | One route loading-boundary completion                | outcome, environment, release                         |

No metric permits route URLs, operation payloads, user/scope/business identifiers,
filenames, provider messages, or arbitrary dimensions. Cardinality must remain bounded.
Thresholds, alerts and service-level objectives require operational approval.
