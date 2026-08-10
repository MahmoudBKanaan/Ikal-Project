# Local Port Register

- Record ID: PORTS-001
- Status: Verified
- Action: B-006
- Verification date: 2026-08-01
- Rule: A port occupied by the intended Ikal service is healthy/expected, not a conflict. Alternatives must be changed coherently in infrastructure, backend, CORS, and frontend configuration.

## Default ports and observed state

| Service | Default port | Observed state | Evidence/authority |
|---|---:|---|---|
| PostgreSQL dev profile | 5433 | In use by healthy `ikal-ops-postgres-dev` container | `docker-compose.dev-ephemeral.yml` |
| Redis dev profile | 6380 | In use by healthy `ikal-ops-redis-dev` container | `docker-compose.dev-ephemeral.yml` |
| Backend dev profile | 8080 | In use by `IkalOpsApplication` under Temurin 21 | `application-dev.yml` |
| Public SPA Vite | 6001 | Reserved | Explicit Vite `server`/`preview` port with `strictPort` |
| Management SPA / IFM Vite | 6002 | Reserved | Explicit Vite `server`/`preview` port with `strictPort` |
| Object-storage API | 10000 | Reserved | Backend Compose/profile host default; container port remains 9000 |
| Object-storage console | 10001 | Reserved | Backend Compose host default; container port remains 9001 |
| Development OIDC | 18080 | Free | Backend dev-profile default; required only when the selected local auth path needs it |

## Approved coordinated alternatives

The following alternative set was verified free on 2026-08-01:

| Service | Alternative | Required coordinated override |
|---|---:|---|
| PostgreSQL | 55433 | Compose host mapping and backend `DB_PORT=55433` |
| Redis | 56380 | Compose host mapping and backend `REDIS_PORT=56380` |
| Backend | 18081 | `SERVER_PORT=18081`; both SPAs' API base URL; CORS origins unchanged unless SPA ports move |
| Public SPA | 15173 | Vite strict port; backend `CORS_ALLOWED_ORIGINS`; browser/runbook URLs |
| Management SPA | 15174 | Vite strict port; backend `CORS_ALLOWED_ORIGINS`; Management SPA docs |
| Object-storage API | 19000 | Compose mapping and `OBJECT_STORAGE_ENDPOINT=http://localhost:19000` |
| Object-storage console | 19001 | Compose mapping |
| Development OIDC | 28080 | Issuer and JWK URLs; identity-provider mapping/config |

Do not silently select individual alternatives. Record the chosen set in `LOCAL_ONLY_DECISION_LOG.md` and keep every dependent URL synchronized.
