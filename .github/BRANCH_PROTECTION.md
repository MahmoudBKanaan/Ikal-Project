# Required Branch Protection

GitHub administrators must apply and verify these rules for `main`, `develop`, and
`release/*`:

- pull requests required; direct pushes and force pushes disabled;
- at least one approval from a CODEOWNER who is not the author;
- stale approvals dismissed after new commits;
- conversation resolution required;
- branches must be current before merge;
- signed commits required when organization policy supports them;
- deletion disabled;
- administrators do not bypass rules except through audited emergency procedure;
- required status checks include `Validate project structure`,
  `IFM frontend verification`, `Backend clean verification`,
  `Flyway migration validation`, and applicable security/container checks;
- linear history or approved squash/rebase strategy;
- conventional-commit validation for IFM pull requests.

SETUP-008 remains incomplete until the remote repository ruleset is inspected and these
settings are confirmed active.
