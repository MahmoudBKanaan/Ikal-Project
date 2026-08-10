# Build and Runtime Requirements

- Record ID: BUILD-REQ-001
- Status: Verified from current build manifests
- Actions: B-003, B-004
- Recorded date: 2026-08-01

## Backend

Sources inspected:

- `${IKAL_WORKSPACE}/backend/pom.xml`
- `${IKAL_WORKSPACE}/backend/.mvn/wrapper/maven-wrapper.properties`
- `${IKAL_WORKSPACE}/backend/mvnw` and `mvnw.cmd`

| Requirement | Required value | Authority |
|---|---|---|
| Java | 21 | Maven property `java.version` |
| Maven | 3.9.10 | Maven Wrapper `distributionUrl` |
| Maven Wrapper | 3.3.2 wrapper JAR | Wrapper properties |
| Spring Boot | 3.5.15 | Maven parent |

Use the checked-in Maven Wrapper from the backend directory. System Maven is optional and does not replace the wrapper pin.

## Frontends

Management SPA sources inspected:

- `${IKAL_WORKSPACE}/IkalMgmtSPA/package.json`
- `${IKAL_WORKSPACE}/IkalMgmtSPA/.nvmrc`
- `${IKAL_WORKSPACE}/IkalMgmtSPA/.node-version`
- `${IKAL_WORKSPACE}/IkalMgmtSPA/pnpm-lock.yaml`

| Project | Node | Package manager | Authority |
|---|---|---|---|
| Management SPA / IFM | 24.14.0 | pnpm 11.9.0 | `engines`, `packageManager`, `.nvmrc`, `.node-version` |
| Public SPA | **≥ 22.12.0** | **npm** (`package-lock.json`) | `IkalFoodsSPA/package.json` `engines.node` |

Clean-clone setup: `LOCAL_SETUP_GUIDE.md` (Y-001). Env inventory: `ENVIRONMENT_VARIABLES.md` (Y-002).

