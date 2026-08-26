# Item Editor

The private, lazy routes are `/menu/items/new` and `/menu/items/:itemId/edit`.
They are children of the Menu navigation area and do not add a second sidebar entry.
The create action from menu detail opens the dedicated editor instead of posting a
placeholder item.

The backend build verifies:

- generated `getItem` requires `menu.read`.
- generated `updateItem` requires `menu.manage`.
- generated `activateItem` requires `menu.manage`.
- generated `markInactive` requires `menu.manage`.
- generated `setAvailability` requires `menu.manage`.
- generated `clarify` requires `menu.manage`.
- generated `previewMenuItem` requires `menu.manage`.
- file upload request/completion requires `file.manage`.
- generated file delete is backend-authorized and deactivates old metadata.

The handwritten adapter exposes only the editor projection. The query key contains the
item ID and company, legal-entity, brand, outlet, and kitchen scope IDs. The shared
scope transition cancels requests, clears server state, closes the detail route, and
returns to `/`.

The route loads menus, active menu categories, reusable products, active SKU variants,
and product/SKU allergen assignments through generated operations. UUIDs remain option
values and are never presented as editable text. Preparation station is constrained to
the generated menu contract enum. Product selectors are omitted when the session lacks
`product.read`.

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
signed target with browser credentials omitted, completes the ticket, and polls the
generated scan-status operation with a bounded shared lifecycle. The item receives the
file ID only after `CLEAN`/`ACTIVE`; rejected, quarantined, infected, failed, deleted, or
timed-out files cannot be attached or previewed. A replaced file is deactivated only
after the item mutation succeeds.

Modifier/specification DTOs exist without management assignment endpoints, so those
assignment controls remain visibly unavailable. Outlet availability is enabled only
with an outlet scope and effective `menu.manage`.

Dirty drafts install the browser unload guard and internal navigation must call
`allowItemEditorNavigation`. A 409 recovery compares only the approved editor field
allowlist, loads the latest server representation, and reapplies only fields explicitly
selected by the user. Blind replay is prohibited. Item responses now expose an
optimistic version and updates require that version.

The protected `GET /api/v1/menu/items/{id}/preview` operation builds the customer
projection on the server, including for inactive drafts, while retaining exact brand
scope enforcement. The editor renders only that projection and does not infer whether
an item is publishable. Anonymous public reads continue to require active publication.

Loading, missing/empty, filtered-empty, permission-limited, validation, conflict,
rate-limit, integration-error, offline, disabled, submitting, and success presentations
are explicit. The live adapter must map safe 403 to permission-limited and safe 404 to
empty after activation.

Only the opaque item UUID required by the approved route may enter the URL. Field
values, image identifiers, descriptions, and scope data are never written to URL
parameters, browser storage, logs, analytics, screenshots, or persistent caches.

Fixtures are handwritten backend-shaped objects containing synthetic names and opaque
IDs only—no production payloads or signed URLs. Automated acceptance covers creation,
selectors, Unicode round-trip, pending/clean/infected scan behavior, invalid hierarchy,
exact scope concealment, protected preview, route configuration, and generated
controller contracts.

| Required sign-off | Status  | Evidence                                             |
| ----------------- | ------- | ---------------------------------------------------- |
| Product           | Pending | Approved workflow/visual acceptance required         |
| Backend           | Pending | Frozen OpenAPI and IFM-BE-006 required               |
| Security/privacy  | Pending | Session, preview and production file review required |
| Accessibility     | Pending | Formal manual review required                        |
| QA                | Pending | Activated staging happy/error-path evidence required |
