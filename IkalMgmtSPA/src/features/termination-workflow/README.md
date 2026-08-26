# IFM-35 Termination workflow

The feature owns the canonical `/hr/terminations` queue, `/hr/terminations/new`
creation form, and `/hr/terminations/:terminationId` detail route. It uses only
the generated list, detail, create, approve, and execute operations.

Creation uses an authoritative active-employee selector and captures bilingual
reason, effective instant, access timing, and the four server checklist inputs.
The backend derives the exact EOS amount and currency from the salary profile;
the browser never calculates money.

Approval is maker-checker protected. `IMMEDIATE` disables the employee account
and revokes sessions during approval. `AT_EFFECTIVE_DATE` records a scheduled
state and performs revocation during execution after the effective instant. The
detail projection displays requester/approver/executor, final calculation, and
revocation status/count/time. Mutations have idempotency keys and no automatic
retry, and sensitive results are not persisted in browser storage.

Focused evidence lives in `termination-workflow.test.tsx`, the route registry
tests, `HRWorkflowDomainTest`, and `TerminationWorkflowServiceTest`.
