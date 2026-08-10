# SEC-010–SEC-015 evidence audit

Date: 2026-07-30  
Method: static source and documentation inspection only. No tests, scanners,
staging calls, or penetration testing were run.

| Task    | Status  | Repository evidence                                                                                                                                                                                                                                                                         | Missing completion evidence                                                                                                                                                                                                                       |
| ------- | ------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| SEC-010 | PARTIAL | `src/shared/files/download.ts` requests a new short-lived grant for each action, rejects expired grants, consumes the URL immediately, and does not return or cache it. Application/CV list policies prohibit signed URLs. Report and audit exports fail closed where contracts are absent. | Approved download-origin validation, backend/CDN `Cache-Control: no-store` and `Referrer-Policy` response evidence, bounded export delivery/expiry, sharing warnings, revocation behavior, and an executed browser/network inspection are absent. |
| SEC-011 | PARTIAL | No application code writes to the Clipboard API or auto-copies secrets. OTP supports user-initiated paste only.                                                                                                                                                                             | An approved classification for copyable sensitive fields, permission/audit behavior, expiry/clearing UX, accessible feedback, and review evidence are absent.                                                                                     |
| SEC-012 | PARTIAL | User and application list adapters mask contact data, HR-request rows suppress sensitive content, and several restricted detail/download paths are permission guarded.                                                                                                                      | Some adapters receive full contact fields and mask them in the browser. Privacy-minimal backend list projections, consistent reveal permissions, audited detail/reveal/download evidence, and coverage of every listed domain are incomplete.     |
| SEC-013 | PARTIAL | `clearSensitiveRuntimeData` cancels requests, clears server state, runs registered cleanup callbacks, removes tracked object URLs, unregisters service workers, and clears IFM caches on terminal cleanup.                                                                                  | There is no centralized policy-driven `visibilitychange` cleanup for sensitive views. The approved list of fields cleared on tab hide and proof that logout/revocation invokes cleanup across every sensitive module are absent.                  |
| SEC-014 | PARTIAL | A draft module-level privacy impact assessment now records data categories, browser handling, controls, dependencies, and unresolved decisions.                                                                                                                                             | Named privacy/legal/security owners, lawful purpose, retention, data-subject handling, provider/transfer decisions, residual-risk acceptance, and formal approval are absent.                                                                     |
| SEC-015 | BLOCKED | The threat model and security evidence audits provide inputs for an independent review.                                                                                                                                                                                                     | No independent reviewer engagement, scope, methodology, report, finding register, retest evidence, or closure of all critical/high findings exists. This task cannot be self-attested by the implementation team.                                 |

## Required release evidence

1. Capture response headers for each export and signed-download endpoint and prove
   that browser/CDN caches and referrers cannot retain or disclose the resource.
2. Approve a copy/reveal classification and implement only the explicitly permitted
   interactions.
3. Replace browser-side masking of full list payloads with privacy-minimal server
   projections wherever sensitive values are not required.
4. Approve a tab-hidden clearing matrix and connect it to sensitive feature cleanup
   registrations without clearing ordinary non-sensitive work.
5. Obtain privacy/legal/security approval of the PIA and record residual risks.
6. Commission an independent penetration test, triage findings, remediate every
   critical/high item, and retain independent retest/closure evidence.
