# ADR-036: Hire Workflow orchestration gap

## Status

Proposed.

## Decision

Employee creation exists under `hr.employee.manage`; user creation and scope
assignment are separate privileged operations. No contract coordinates application
acceptance, documents, employee/account creation, roles/scopes, outlet assignment,
approvals, recovery, and activation.

Register `/hr/hire` behind default-false `hireWorkflow`. Model verified permissions
independently and never treat their combination as authority to complete hiring.
Activation requires IFM-BE-032, P0D-012, frozen OpenAPI, audited atomic/resumable
semantics, and session/scope integration.
