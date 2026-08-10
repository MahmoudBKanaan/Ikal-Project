# Local Toolchain Verification

- Record ID: TOOLCHAIN-001
- Status: Partially verified; runtime alignment open
- Action: B-005
- Verification date: 2026-08-01
- Platform observed: Windows 10 amd64

| Tool | Required/expected | Observed | Result |
|---|---|---|---|
| Git | Installed | 2.45.1.windows.1 | Pass |
| Java for backend build | Java 21 | `JAVA_HOME` Temurin 21.0.11; Maven Wrapper uses 21.0.11 | Pass for wrapper build |
| Default `java` on PATH | Java 21 preferred | Oracle Java 22.0.2 | Open: align PATH for unambiguous clean-workstation commands |
| Maven Wrapper | 3.9.10 | 3.9.10, wrapper executed from `backend/` | Pass |
| System Maven | Optional | 3.9.16 using Java 21.0.11 | Informational; use wrapper |
| Node.js | 24.14.0 for existing frontend | PATH: 22.18.0; bundled workspace runtime: 24.14.0 | Open: install/select 24.14.0 in normal developer shell |
| pnpm | 11.9.0 | 11.9.0 | Pass; reverify under selected Node 24.14.0 |
| Corepack | Available | 0.33.0 | Pass |
| Docker CLI | Installed | 29.5.3 | Pass |
| Docker daemon | Running | 29.5.3 | Pass |
| Docker Compose | Installed | v5.1.4 | Pass |
| Chrome | Supported browser installed | 150.0.7871.187 | Pass |
| Edge | Supported browser installed | 150.0.4078.105 | Pass |

## Required remediation before B-005 completion

1. Make Java 21 the `java` resolved by the documented clean-workstation shell, or make every command deterministically use `JAVA_HOME` and verify it before execution.
2. Install/select Node 24.14.0 in the normal developer shell and verify `node --version` plus `pnpm --version` from both frontend directories.
3. Add Public SPA runtime/package-manager pins during scaffold creation.

The presence of a tool in a Codex-specific bundled runtime is verification evidence, but it is not a portable clean-workstation installation method. The local runbook must document a supported installation/version-selection procedure.

