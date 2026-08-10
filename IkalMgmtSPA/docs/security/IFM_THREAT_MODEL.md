# IFM Frontend Threat Model

Status: DRAFT — review and validation required  
Date: 2026-07-30  
Accountable role: Security lead (person unassigned)  
Reviewer role: Independent security reviewer (person unassigned)

## Scope and authority

This model covers the IFM browser application, its static hosting/edge, backend API,
authentication/session boundary, third-party providers, file delivery, exports, and
frontend dependency/build chain. Backend authorization and server state remain final.
Unapproved product/security policies are recorded as blockers rather than invented.

## Assets

- access and refresh credentials, MFA/OTP state, session inventory and revocation;
- effective permissions and company/legal-entity/brand/outlet/kitchen scopes;
- customer, applicant, employee, complaint, audit, and security information;
- menu/content drafts, publication state, order/payment state and exact totals;
- private files, upload grants, signed URLs, exports, audit evidence and request IDs;
- source, dependencies, build artifacts, runtime configuration and release identity.

## Trust boundaries

1. Browser DOM and in-memory application state.
2. Static host/CDN/edge and runtime configuration.
3. Browser-to-backend HTTPS/CORS/CSRF boundary.
4. Backend authorization, database, audit and worker boundary.
5. Object storage, malware scanner, messaging and monitoring providers.
6. Package registry, CI runner, artifact store and deployment control plane.

## Threat register

| Area                 | Representative threats                                                                                                  | Required controls/evidence                                                                                                                              | Current assessment                                                     |
| -------------------- | ----------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------- |
| Authentication       | enumeration, credential stuffing, brute force, OTP replay/interception, open redirect, CUSTOMER/APPLICANT admission     | generic errors, server throttling/`Retry-After`, approved MFA, safe return paths, INTERNAL session bootstrap, no secret persistence/logging             | PARTIAL; P0D-004/P0D-005 and production messaging remain blocked       |
| Session theft        | XSS token theft, refresh replay, CSRF with cookies, fixation, stale elevated session, unsafe multi-tab state            | approved credential placement, rotation/reuse detection, CSRF for cookie mode, inactivity/absolute expiry, revocation, cache/form clearing, CSP         | PARTIAL; selected browser session architecture is unapproved           |
| XSS                  | stored/reflected/DOM XSS, rich-text/script injection, unsafe URL, compromised third-party script                        | React text rendering, no arbitrary HTML, approved sanitizer if formatted HTML is activated, URL allowlists, strict host CSP, dependency review          | PARTIAL; no SPA host CSP or approved rich-text sanitizer policy        |
| CSRF                 | cross-origin state mutation, login/logout CSRF, weak SameSite/origin validation                                         | bearer mode without ambient credentials or cookie mode with CSRF token, exact credentialed CORS, Secure/HttpOnly/SameSite cookies                       | PARTIAL; backend branches exist, P0D-004/staging evidence absent       |
| Clickjacking         | framing sensitive UI and tricking high-risk actions                                                                     | `frame-ancestors 'none'`, `X-Frame-Options: DENY`, visible confirmations, step-up where approved                                                        | PARTIAL; backend API headers exist, SPA hosting headers unconfigured   |
| Permission bypass    | hidden-button bypass, direct API call, stale permission cache, self-lockout/last-admin loss                             | backend authorization final, exact permission codes, high-risk policy, reauthorization after access changes, concealed resources, audit                 | PARTIAL; P0D-008 and complete lifecycle/session effects unresolved     |
| Cross-scope leakage  | guessed UUIDs, query manipulation, cache-key collision, stale data after scope change, export scope mismatch            | backend scope predicates, full-scope query keys, cancellation/eviction, concealed 404, two-brand tests, server-filtered exports                         | PARTIAL; source safeguards exist, integrated two-brand evidence absent |
| File upload/download | extension/MIME spoofing, malware, overwrite, public bucket, grant replay, signed URL leakage, unauthorized download     | private opaque keys, one-time grants, completion verification, authentic malware scan/quarantine, short-lived authorized downloads, no-store/audit      | BLOCKED by P0D-018/BKG-024                                             |
| Exports              | excessive/unmasked data, unbounded range, insecure delivery, cached/shared artifact, missing audit                      | explicit permission/scope, approved formats/ranges/masking, step-up/reason where required, asynchronous secure delivery, expiry/deletion/audit          | BLOCKED by P0D-019                                                     |
| Supply chain         | malicious/compromised package, lockfile drift, CI secret theft, artifact substitution, vulnerable transitive dependency | pinned runtime/lockfile, review, license/vulnerability scanning, minimal SDKs, SBOM, immutable signed/provenanced artifact, emergency upgrade procedure | PARTIAL; tooling exists, independent production evidence absent        |

## Abuse cases requiring explicit verification

- Reuse an expired/revoked refresh token from another tab/device.
- Submit a high-risk mutation after permission or scope revocation.
- Guess another brand's UUID through URL, query, export and cached response.
- Inject markup/script/event handlers/unsafe links into every content surface.
- Replay upload completion or use a signed URL after expiry/logout/scope change.
- Generate an export outside allowed scope/range or retrieve it without permission.
- Frame the deployed SPA and attempt clickjacking on confirmation dialogs.
- Replace a dependency/build artifact while preserving an apparently valid release ID.

## Residual-risk and review gates

- Accept P0D-004, P0D-005, P0D-008, P0D-009, P0D-018, and P0D-019.
- Define and deploy SPA CSP/security headers at the actual hosting layer.
- Approve rich-text input, storage, sanitization, preview and publication policy.
- Complete staging abuse-case verification and QA-007 runtime data inspection.
- Complete dependency audit, SBOM/provenance, independent security review and
  penetration test.
- Record findings with severity, owner, deadline, mitigation, retest and explicit
  authorized risk acceptance. No undocumented waiver is permitted.

No tests, scanners, or penetration activities were performed for this draft.
