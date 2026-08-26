# Employee Form

The lazy route `/hr/employees/:employeeId/edit` supports edit mode and the canonical `employeeId=new` IFM-32 creation workflow.

Creation uses generated `orchestrateEmployeeCreation` and `resumeEmployeeCreation` operations with `hr.employee.manage`, idempotency keys, and no automatic mutation retries.

## Creation workflow

The accessible five-step form covers identity; assignment and dates; optional account provisioning; roles and exact scopes; and private employee documents. Legal entities, brands, outlets, departments, roles, and access scopes come from generated backend catalogue operations.

Documents use the shared private ticket, upload, completion, scan, and CLEAN/ACTIVE lifecycle. Only file IDs, types, and optional expiry dates enter HR; storage keys and signed URLs are never retained.

## Recovery and privacy

The response renders each backend step as COMPLETED, SKIPPED, FAILED, COMPENSATED, or BLOCKED. A PARTIAL response retains the employee ID and in-memory draft; the next explicit submission calls the resume operation.

Employee and orchestration data use zero-persistence caching and are cleared on scope or session changes. Focused tests cover successful creation, compensated account failure with blocked access steps, exact create/resume paths, strict response adaptation, and stepped rendering.
