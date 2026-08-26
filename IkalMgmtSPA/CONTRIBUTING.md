# Contributing to IFM

## Before work starts

- Read and follow the adopted
  [Knowledge Base v3.1 authority policy](docs/governance/KB_AUTHORITY.md)
  ([ADR-049](docs/decisions/ADR-049-adopt-kb-v3-1.md)). Older IFM scope documents are
  [historical](docs/governance/HISTORICAL_IFM_SCOPE.md).
- Choose an approved task from the project board.
- Confirm its dependencies are complete and its owner/reviewer are assigned.
- Do not implement a blocked product decision or invent a backend contract.
- Use `feature/<task-id>-<description>`, `bugfix/<task-id>-<description>`, or
  `hotfix/<task-id>-<description>`.

## Development

Use the pinned Node and pnpm versions:

```powershell
pnpm install --frozen-lockfile
pnpm check
```

Commits follow Conventional Commits:

```text
feat(orders): add scoped order board filters
fix(auth): clear sensitive caches after logout
docs(api): record management contract baseline
```

## Pull requests

- Keep changes scoped to one task or coherent dependency set.
- Identify the KB requirements affected. If the change deviates from the KB, link an
  accepted ADR; an unapproved deviation must not be implemented or merged.
- Update the screen/API/permission matrix and knowledge base when required.
- Include tests, Arabic/English and RTL/LTR impact, security/privacy impact, and
  evidence.
- Never weaken CI, type safety, permissions, audit, redaction, or feature gates to make
  a change pass.
- Obtain the assigned reviewer’s approval before merge.
