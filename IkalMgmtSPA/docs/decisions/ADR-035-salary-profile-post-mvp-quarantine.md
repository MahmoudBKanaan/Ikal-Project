# ADR-035: Salary Profile post-MVP quarantine

> **HISTORICAL — not current implementation scope.**
>
> Recorded under IKAL Management SPA KB v1.0 / the pre-v3.1 MVP boundary. Retained as source evidence only.
>
> **Current authority:** IKAL Unified Canonical Knowledge Base **v3.1** (15 August 2026), including both v3.1 addenda. Canonical file `/Knowledge Base.txt`, SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`. See [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and [ADR-049](ADR-049-adopt-kb-v3-1.md).
>
> Do not use this document to exclude a v3.1 capability from local-dev work. A missing backend contract is a defect against v3.1, not an out-of-scope item. Fail-closed flags until that contract exists are defect mitigation only.

- **Status:** Superseded by [ADR-049](ADR-049-adopt-kb-v3-1.md) for implementation scope

## Status (original)

Proposed.

## Context

The KB classifies payroll as post-MVP. The backend has no activated payroll module
or approved Salary Profile OpenAPI, DTO, permission, scope, money, audit, privacy,
or retention contract.

## Decision

Register UUID-only `/hr/employees/:employeeId/salary` behind default-false
`payroll`, with no navigation entry. Define no salary fields or guessed permission
codes. Every access decision fails closed and disabled navigation performs no API
activity.

Reserve a future query key containing all five scope identifiers and employee ID.
Prohibit persistent cache, storage, logging, analytics, screenshots, and salary-data
fixtures. Provide only a responsive bilingual contract-unavailable boundary.
IFM-BE-031 is the required activation contract for compensation components,
payment details, effective dates, lifecycle, masking, dual control, restricted APIs,
audit, retention, security review, and isolation tests. Real salary or bank details
are prohibited from fixtures and evidence.

## Consequences

The route and isolation behavior can be verified without presenting a fake payroll
feature. Activation requires a separately accepted post-MVP decision and complete
backend, legal/privacy, audit, security, exact-money, retention, and operational
contracts.
