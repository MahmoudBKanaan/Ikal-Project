# Conditional Infrastructure Evidence — 2026-08-01

- Evidence ID: TEST-CONDITIONAL-INFRA-2026-08-01
- Scope: D-008 through D-012
- Result: Configuration and production-source compile passed

| Check | Result |
|---|---|
| Backend Maven Wrapper compile | Exit 0; 1,195 Java 21 production sources compiled |
| Deterministic scanner smoke | PASS for clean, pending, rejected/infected, and failure outcomes |
| Compose model validation | Exit 0 |
| Persistent services | PostgreSQL, Redis, and MinIO healthy; initializer exited 0 |
| Host connectivity | Ports 5433, 6380, and 9000 reachable |
| Container DNS | `postgres`, `redis`, and `object-storage` resolved on `ikal-local` |
| Backend start/reset scripts | PowerShell parser reported no syntax errors |
| Local env exclusion | `git check-ignore -v .env.dev` matched `backend/.gitignore` |
| Email sink | Not Applicable by inspected call path |
| Queue/broker | Not Applicable by inspected dev profile and event/outbox path |

The committed scanner unit test source additionally covers AUTO mapping and configured override. Maven test execution remains blocked by the separately recorded unrelated test-source compilation defect in `MenuItemPriceMapperTest`; production-source compilation and the standalone scanner smoke both succeeded.
