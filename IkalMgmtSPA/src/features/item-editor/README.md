# Item Editor

The private, lazy route is `/menu/items/:itemId/edit`. It is a child of the Menu
navigation area and does not add a second sidebar entry. Direct refresh accepts a UUID
only.

The backend build verifies:

- `GET /api/v1/menu/items/{id}` requires `menu.read`.
- `PATCH /api/v1/menu/items/{id}` requires `menu.manage`.
- `POST /api/v1/menu/items/{id}/activate` requires `menu.manage`.
- `POST /api/v1/menu/items/{id}/deactivate` requires `menu.manage`.
- `POST /api/v1/menu/items/{id}/availability` requires `menu.manage`.
- `POST /api/v1/menu/items/{id}/clarifications` requires `menu.manage`.
- file upload request/completion requires `file.manage`.
- `DELETE /api/v1/files/{id}` is backend-authorized and deactivates old metadata.

The handwritten adapter exposes only the editor projection. The query key contains the
item ID and company, legal-entity, brand, outlet, and kitchen scope IDs. The shared
scope transition cancels requests, clears server state, closes the detail route, and
returns to `/`.

`itemEditor` defaults to false. Keep the route non-functional until the frozen OpenAPI
baseline, current-user permission/scope projection, P0D-009 hierarchy, and production
file workflow dependencies are approved. A safe unavailable response performs no
request or prefetch.

The responsive form uses the shared bilingual field group: side by side at desktop and
stacked at the shared mobile breakpoint. Every action is a labeled keyboard/touch
control with no hover dependency. Arabic content remains RTL, English and enum/code
values use isolated LTR controls. The current item contract contains no time instant or
money value, so Asia/Riyadh conversion and backend currency rendering are not
applicable to this screen.

The query key is
`["menu", "item-editor", companyId, legalEntityId, brandId, outletId, kitchenId, itemId]`.
The exact action permissions are `menu.read`, `menu.manage`, and `file.manage`;
no role name grants an action.

Image orchestration requests `MENU_IMAGE`, directly uploads to the private one-time
signed target with browser credentials omitted, then completes the ticket. Completion
is treated as scan-pending. A replacement is attached and the old file deactivated
only if the completion receipt is already `CLEAN`/`ACTIVE`; otherwise both operations
remain blocked. The backend currently exposes no authenticated file-status read
operation, so asynchronous scan polling cannot be invented.

Category/product IDs are present on the item response, but approved management routes
for those editors do not exist. Modifier/specification DTOs exist without management
assignment endpoints. These controls remain visibly unavailable. Outlet availability
and clarification mutations are verified but stay disabled until the screen receives
effective `menu.manage` and activated scope/session transport.

Dirty drafts install the browser unload guard and internal navigation must call
`allowItemEditorNavigation`. A 409 recovery compares only the approved editor field
allowlist, loads the latest server representation, and reapplies only fields explicitly
selected by the user. Blind replay is prohibited. The current item response exposes no
optimistic version, so live conflict recovery remains gated by IFM-BE-006.

The backend exposes a public active-item projection, but no protected draft preview
that guarantees the same customer projection rules. The editor therefore shows
Preview unavailable and never sends draft identifiers or unpublished content through
the public endpoint.

Loading, missing/empty, filtered-empty, permission-limited, validation, conflict,
rate-limit, integration-error, offline, disabled, submitting, and success presentations
are explicit. The live adapter must map safe 403 to permission-limited and safe 404 to
empty after activation.

Only the opaque item UUID required by the approved route may enter the URL. Field
values, image identifiers, descriptions, and scope data are never written to URL
parameters, browser storage, logs, analytics, screenshots, or persistent caches.

Fixtures are handwritten backend-shaped objects containing synthetic names and opaque
IDs only—no production payloads or signed URLs. Acceptance evidence:
`item-editor.test.tsx`, route configuration tests, feature-flag tests,
`e2e/item-editor.spec.ts`, and the repository `pnpm check` gate. Product, backend,
security/privacy, accessibility, and QA sign-off remain outstanding.

| Required sign-off | Status  | Evidence                                             |
| ----------------- | ------- | ---------------------------------------------------- |
| Product           | Pending | Approved workflow/visual acceptance required         |
| Backend           | Pending | Frozen OpenAPI and IFM-BE-006 required               |
| Security/privacy  | Pending | Session, preview and production file review required |
| Accessibility     | Pending | Formal manual review required                        |
| QA                | Pending | Activated staging happy/error-path evidence required |
