# Deployment

IFM follows the documented dev, staging, pilot, and production milestones. CI produces
the verified frontend build; deployment uses the exact immutable candidate that passed
the gate.

Production deployment remains blocked until the P0 decisions and DONE-001 through
DONE-007 are satisfied. Environment files contain public configuration only. Secrets,
provider credentials, and runtime authorization remain outside the frontend artifact.

Post-MVP activation uses a separate approval and feature-flag release. It is not bundled
silently with MVP deployment.

The web host must rewrite unknown document requests to `index.html` while preserving the
original path. This supports direct refresh and deep links such as `/auth/login`. API
and static-asset paths must never use the SPA fallback.

Release packaging and mandatory hosting behavior are defined in the
[hosting contract](HOSTING_CONTRACT.md). The workflow creates an artifact, SBOM and
checksums; it does not authorize or perform a production deployment.
