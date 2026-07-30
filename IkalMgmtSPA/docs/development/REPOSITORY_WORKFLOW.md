# IFM Repository and Branch Workflow

## Repository boundary

`IkalMgmtSPA` is the dedicated IFM frontend application surface inside the existing
Ikal project repository. It owns its package manifest, lockfile, runtime pins, source,
tests, contracts, and frontend documentation. It does not create a nested `.git`
directory because the project already has an authoritative root repository and CI
workflow.

If Ikal later separates IFM into an independent remote repository, preserve history and
record the migration through an ADR rather than copying an untraceable snapshot.

## Branches

- `main`: protected production history.
- `develop`: protected integration branch.
- `release/<version>`: release stabilization only.
- `feature/<task-id>-<description>`: scoped feature work.
- `hotfix/<task-id>-<description>`: urgent production correction.

The existing project workflow also accepts `bugfix/**`. New IFM work references its
immutable task ID in the branch, commits, pull request, tests, and evidence.

Direct production deployment is prohibited. Pull requests require the assigned reviewer
and passing CI. Releases use immutable artifacts and the documented dev, staging,
pilot, and production milestones.
