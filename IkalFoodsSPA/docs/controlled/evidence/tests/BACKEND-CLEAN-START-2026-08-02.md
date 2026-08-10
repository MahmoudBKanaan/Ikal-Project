# Backend Clean Start Evidence — 2026-08-02

- Evidence ID: TEST-BACKEND-CLEAN-START-2026-08-02
- Scope: E-001 through E-005
- Result: Passed

| Check | Result |
|---|---|
| Confirmed clean infrastructure reset | PASS; database, cache, and object-storage volumes removed and recreated |
| Required service health | PostgreSQL, Redis, and MinIO healthy |
| First dev backend start | PASS; `/actuator/health` returned 200 |
| Clean Flyway migration | PASS; 146 migrations applied through v146 |
| Flyway failure count | 0 |
| First history fingerprint | `146|146|0|ddaa0f5ca26f942f1816b44eb3b70435` |
| Second dev backend start | PASS; `/actuator/health` returned 200 |
| Second history fingerprint | Unchanged: `146|146|0|ddaa0f5ca26f942f1816b44eb3b70435` |
| PostgreSQL unavailable | Health returned HTTP 503 |
| PostgreSQL restored | Health recovered to HTTP 200 without database repair |

The second backend instance remains the active dev-profile process after verification.
