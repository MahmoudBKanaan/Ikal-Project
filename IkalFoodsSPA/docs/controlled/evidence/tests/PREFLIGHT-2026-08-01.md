# Local Preflight Evidence - 2026-08-01

- Record: PREFLIGHT-EVIDENCE-001
- Action: B-012
- Command: `./scripts/preflight-local.ps1` from `${IKAL_WORKSPACE}`
- Exit code: 0
- Result: Pass with two non-blocking version-alignment warnings

## Passed checks

- Git, Java, Node.js, pnpm, and Docker commands are available.
- Maven Wrapper 3.9.10 runs with Java 21.
- pnpm matches 11.9.0.
- Docker daemon and Docker Compose are available.
- Public SPA and backend dev environment templates and ignored local copies exist.
- PostgreSQL 5433 and Redis 6380 are owned by the expected healthy Ikal dev containers.
- Backend 8080 is owned by the expected Java process.
- Management SPA 5174 is owned by the expected Node process.
- Public SPA 5173 is free.
- Conditional object-storage 9000/9001 and OIDC 18080 ports are free.

## Warnings retained

- Default Java on PATH is not Java 21; the Maven Wrapper successfully uses Java 21.
- Default Node is 22.18.0 rather than the existing frontend pin of 24.14.0.

These warnings remain tracked in `TOOLCHAIN-001` and do not conceal the runtime-alignment work required before clean-clone operational evidence.

