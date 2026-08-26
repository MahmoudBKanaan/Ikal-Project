# IFM production release notes

> Draft production notes. The “post-MVP modules remain disabled” limitation below is
> **historical for local-dev implementation scope**. Knowledge Base v3.1 is the sole
> implementation scope ([ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md)). This draft
> is not a production release.

Status: **DRAFT — NOT APPROVED FOR PRODUCTION**

| Field                             | Value           |
| --------------------------------- | --------------- |
| Frontend release/artifact SHA-256 | Pending         |
| Backend release                   | Pending         |
| OpenAPI SHA-256                   | Pending         |
| Deployment date/window            | Pending         |
| Approvers                         | Pending         |
| Support contacts                  | Pending P0D-016 |

## Enabled features

None approved. The source feature catalogue remains fail-closed until backend module
activation and route/permission evidence are approved.

## Known limitations

- no approved frontend/backend release combination;
- several contracts and production providers remain partial or blocked;
- accessibility, security, performance, staging UAT and production smoke gates remain
  incomplete;
- post-MVP modules remain disabled.

## Rollback

Use the previous matrix-approved immutable artifact and follow
`docs/development/CONTROLLED_ROLLOUT_AND_ROLLBACK.md`. Do not rebuild during rollback.
