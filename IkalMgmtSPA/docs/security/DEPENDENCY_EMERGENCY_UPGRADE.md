# Dependency Emergency Upgrade Procedure

Status: DRAFT — owner assignment and CI integration required  
Date: 2026-07-30

1. Record the advisory, affected package/range, exploitability, reachable IFM surface,
   severity, public disclosure time and incident reference without copying secrets or
   production data.
2. Confirm the package through the committed lockfile and dependency graph. Do not
   update unrelated packages.
3. Prefer the smallest compatible patched version. Review release notes, integrity,
   provenance, license and maintainer/package-name changes.
4. Update manifest and lockfile together through the approved package manager. Treat
   unexpected transitive or lifecycle-script changes as a security review trigger.
5. Run the full required CI/security suite when execution is authorized. This document
   does not waive tests.
6. Review generated artifact contents, SBOM/provenance, source-map policy and third-
   party data-flow changes.
7. Deploy through controlled staging and rollout, verify monitoring, then record the
   compatible frontend/backend versions.
8. If no patch exists, disable the affected feature/dependency through an approved
   fail-closed mechanism or remove it; document compensating controls and a deadline.
9. Escalate critical/high exploitable findings through incident response. Production
   exceptions require named security approval, expiry and tracked remediation.
10. Publish a privacy-safe closure record with advisory, versions, evidence links,
    reviewer and deployment/rollback result.

Never bypass the lockfile, disable integrity checks, introduce an unreviewed registry,
or paste registry credentials/tokens into repository files or logs.
