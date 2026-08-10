# Employee Form

Private UUID-only lazy edit route `/hr/employees/:employeeId/edit`, gated by
default-false `employeeForm`.

Edit load uses `GET /api/v1/hr/employees/{id}` with
`hr.employee.sensitive.read`; save uses `PATCH /api/v1/hr/employees/{id}` with
`hr.employee.sensitive.update` at the target legal-entity or brand scope. The
backend also supports create with `POST /api/v1/hr/employees` and
`hr.employee.manage`, but no create route is registered by SCR-32-001.

The strict form adapter contains only the HTTP projection. Update sends legal entity,
brand, bilingual names, phone, optional email, and date-only hire date. Company,
employee number, status, and lifecycle are server-owned/immutable on edit.

The edit query key contains company, legal entity, brand, outlet, kitchen, and
employee ID. A change to any identifier cancels the in-flight request, clears the
read cache and sensitive form state, closes the edit view, and returns to
`/hr/employees`; persistent caching is prohibited.

Desktop uses a two-column form, tablet retains equivalent two-column field coverage,
and mobile stacks the same fields and Save action. Arabic/English labels and
explicit RTL/LTR inputs are equivalent, while UUIDs are bidi-isolated. Hire date is
date-only and is never timezone-converted. The contract exposes no instants or money,
so Asia/Riyadh instant formatting and backend currency display are documented as
not applicable rather than fabricated.

Loading, empty, scope-filtered empty, permission-limited, validation, conflict,
stale-version, rate-limit, integration-error, offline, disabled, submitting,
concealed not-found, and success states are represented accessibly.

The route remains disabled pending P0D-009/P0D-012, frozen OpenAPI, session/scope
integration, privacy-safe form behavior, and ADR-034.

## API, permissions and query keys

- Edit read: `GET /api/v1/hr/employees/{id}`;
  `hr.employee.sensitive.read`.
- Edit save: `PATCH /api/v1/hr/employees/{id}`;
  `hr.employee.sensitive.update`.
- Supported create command: `POST /api/v1/hr/employees`;
  `hr.employee.manage`. No create route is registered.
- Edit query key:
  `["hr","employee-form",companyId,legalEntityId,brandId,outletId,kitchenId,employeeId]`.
- Backend authorization and target legal-entity/brand scope are final.
- Feature flag: `employeeForm`, default `false`.

## Privacy and fixtures

Only the opaque employee UUID may enter the edit URL. Names, phone, email, hire
date, assignment IDs, request bodies, and responses must not enter local/session
storage, persistent query caches, logs, analytics, error breadcrumbs, production
screenshots, or stale caches. Clear them on logout, terminal session failure,
permission loss, or any scope change. Automated fixtures are synthetic and use the
reserved `.invalid` domain; no production screenshots or copied payloads are used.

## Evidence and remaining acceptance

Component tests cover strict adaptation, create/update commands, validation,
independent permissions, five-scope isolation/eviction, privacy, all shared states,
create/edit rendering, immutable edit employee number, and RTL/LTR equivalence.
Playwright covers disabled direct navigation, refresh, malformed UUID, zero backend
requests, empty browser storage, and desktop/mobile projects.

Activated happy path, backend denial, session expiry, and backend failure remain
blocked by current-session integration, frozen OpenAPI, and activation. Outlet,
status lifecycle, optional account creation, document checklist, version conflict,
and any create route remain blocked by IFM-BE-030.

## Relationships, recovery and post-save behavior

Relationship choices are server-only and independently scope-keyed. The verified
sources are `GET /api/v1/legal-entities`, `GET /api/v1/brands`, and
`GET /api/v1/outlets`; inactive options are filtered for usability and backend
relationship/scope validation remains final. Outlet is loaded only as dependency
evidence because the employee request has no outlet field. No brand or outlet record
is hard-coded.

Dirty forms use the shared unload/internal-navigation confirmation policy. A
conflict reloads the latest projection, compares only the approved update allowlist,
and reapplies only fields explicitly selected by the user. Blind mutation replay is
prohibited. Because the employee response has no optimistic version, activated
stale-version recovery remains blocked by IFM-BE-030. Backend field errors map only
to known field IDs and discard rejected values from the UI error model.

Account creation stays unselectable: there is no atomic/resumable orchestration or
partial-failure recovery contract. Document upload stays disabled until the private
ticket/upload/complete/scan adapters and IFM-BE-029 are production-ready. No storage
key or signed URL is modeled.

After a successful server response, the only approved destination is the returned
UUID at `/hr/employees/:employeeId`. Directory, Employee Detail, and Employee Form
query keys for the active five-level scope are invalidated before navigation. Live
mutation wiring remains gated by session/OpenAPI activation.
