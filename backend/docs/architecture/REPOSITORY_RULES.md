# Repository Rules

Authoritative source for repository hygiene in the Ikal Operations Server backend.
These rules align with Server Knowledge Base (SKB) v3 delivery and coding-agent standards.

The Spring Boot backend is the system of record. The Git repository must contain only
source, configuration, migrations, documentation, and other intentional project assets.
Generated and local runtime artifacts must never be treated as deliverable code.

## Rule R-001 — Generated build output must never be committed

**Status:** Mandatory  
**SKB basis:** Repository and documentation standards; coding agent rules; clean delivery tree

### Statement

Generated build output must never be committed to this repository.

This includes, without limitation:

| Artifact | Examples |
|----------|----------|
| Maven build tree | `target/` |
| Compiled bytecode | `*.class` |
| Packaged binaries from local builds | `*.jar`, `*.war`, `*.ear` produced under `target/` |
| Annotation processor / generated sources under the build tree | `target/generated-sources/`, `target/generated-test-sources/` |
| Test and coverage reports | `target/surefire-reports/`, `target/failsafe-reports/`, `coverage/`, `jacoco.exec` |
| Other machine-local build caches produced by the build | IDE compiler outputs under the project build directory |

### Allowed exception

The committed Maven Wrapper bootstrap jar is **not** treated as generated build output:

- Path: `.mvn/wrapper/maven-wrapper.jar`
- Purpose: allow clean clones and CI to run without a preinstalled system Maven

All other JAR files under the project remain forbidden unless an explicit future SKB-approved exception is documented here.

### Enforcement

1. **`.gitignore`** must exclude `target/`, `*.class`, and generic `*.jar` / `*.war` / `*.ear` build products.
2. **`.gitignore`** must keep the wrapper exception `!.mvn/wrapper/maven-wrapper.jar`.
3. **Pull requests and commits** must not add, update, or restore any path under `target/`.
4. **Local builds** may create `target/` on disk; that directory is disposable local state only.
5. **Architecture tests** in `RepositoryHygieneTest` and `RepositoryRulesDocumentationTest` guard this rule.

### Developer and agent obligations

- Do not stage or commit `target/` after `mvn package`, `mvn test`, or IDE builds.
- If `target/` appears in a change set, remove it before commit.
- Prefer `git status` / `git diff --cached` review for accidental build artifacts.
- Coding agents must remove generated `target/` from delivered trees when present (SKB delivery hygiene).

### Rationale

- Build output is non-source, machine-specific, and regenerable from source.
- Committing it bloats the repository, creates merge noise, and risks shipping stale binaries.
- Clean clones and CI must rebuild from source using the Maven Wrapper and Flyway-managed schema.

---

## Rule R-002 — Local PostgreSQL data must never be committed

**Status:** Mandatory  
**SKB basis:** Development environments (local); no production secrets or real personal data in local trees; clean delivery tree

### Statement

Local PostgreSQL data must never be committed to this repository.

This includes, without limitation:

| Artifact | Examples |
|----------|----------|
| Docker Compose PostgreSQL volume data | `docker/.data/` |
| Nested PostgreSQL data directories under Docker local mounts | `docker/.data/postgres/`, PGDATA files, WAL, tablespace files |
| Other local database volume mounts under the project tree | Any path used as a bind-mounted PostgreSQL data directory for local/dev Compose |
| Dumped local database files that contain runtime state | Accidental `*.sql` dumps of local personal/fake operational data placed under Docker data dirs |

Schema truth for the backend is **Flyway migrations** under `src/main/resources/db/migration/`, not local volume contents.

### Allowed (source) artifacts

The following are **source configuration**, not PostgreSQL runtime data, and may be committed:

- `docker-compose.yml`
- `docker/docker-compose.local.yml`
- Flyway SQL migrations and seed migrations
- Documentation describing how to start local Postgres

### Enforcement

1. **`.gitignore`** must exclude `docker/.data/`.
2. **Pull requests and commits** must not add, update, or restore any path under `docker/.data/`.
3. **Local development** may create `docker/.data/` when Postgres containers start; that directory is disposable local state only.
4. **Delivery trees** must not include `docker/.data/` (remove it if present before handoff).
5. **Architecture tests** in `RepositoryHygieneTest` and `RepositoryRulesDocumentationTest` guard this rule.

### Developer and agent obligations

- Do not stage or commit `docker/.data/` after `docker compose up` or local Postgres startup scripts.
- If `docker/.data/` appears in a change set, remove it before commit.
- Rebuild local schema with Flyway (`scripts/flyway-migrate.ps1` / CI Flyway steps), never by copying volume files between machines.
- Coding agents must remove local PostgreSQL runtime data from delivered trees when present (SKB delivery hygiene).
- Local environments must not hold real production customer or employee data (SKB environment rules).

### Rationale

- PostgreSQL volume files are binary, host-specific, non-reviewable, and often huge.
- Committing them risks leaking credentials, PII, or stale operational state.
- SKB requires environment-driven, portable local/dev/staging/production setup; schema is versioned via Flyway, not via volume snapshots in Git.

---

## Related rules

Additional repository hygiene rules:

- Environment files (`.env`, `.env.*` except `.env.example`), logs, and secret material must never be committed.
- See also: `.gitignore`, `docs/security/NON_NEGOTIABLE_RULES.md` (production secrets).

When rules conflict with older documentation, **SKB v3** and this file govern repository hygiene for the backend.

For obsolete business knowledge (brands, legal entities), see [`OBSOLETE_KNOWLEDGE_BASES.md`](OBSOLETE_KNOWLEDGE_BASES.md).
