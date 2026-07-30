# Menu List

The lazy private route is `/menus`. Menu navigation becomes a link only when `menuList`
is explicitly enabled; the flag defaults false and direct access fails closed.

Verified backend contract:

- `GET /api/v1/menu`
- required query: `brandId`
- read permission: `menu.read`
- mutation permission: `menu.manage`
- response: `ApiResponse<List<MenuResponse>>`

The adapter exposes only menu ID, brand ID, bilingual name, and status. The query key
contains all five scope dimensions. Shared scope transitions cancel and clear
incompatible menu data.

Read-only users see cards but no create/edit action. Manage actions render only from
an effective `menu.manage` signal and remain subject to backend 403/404. Responsive
cards provide equivalent desktop/tablet/mobile controls. OpenAPI and live session
authorization remain blocked, so production requests and mutations are disabled.

Arabic RTL and English LTR names and labels use the selected locale. Raw identifiers
are not displayed. `MenuResponse` has no timestamp or monetary value, so Riyadh and
currency formatting are not applicable.

Presentation covers loading, true-empty, filtered-empty, permission-limited,
validation, conflict, rate-limit, integration error, offline, disabled/submitting, and
success. No live menu data enters URLs, storage, logs, analytics, screenshots,
fixtures, or persistent caches.

Component evidence covers adapter validation, scope keys, read/manage visibility,
states, errors, and RTL/LTR. Browser evidence covers desktop/mobile direct URL and
refresh while disabled. Authenticated happy path, denial, expiry, and backend-failure
E2E remain blocked by AUTH-002, P0D-009, OpenAPI, and `menuList` activation.

The list supports local search/status filtering over the authorized response and stable
name sorting. Brand is fixed by active scope. Outlet filtering is not rendered because
the operation does not support it. Detail links use `/menus/:menuId`.

Counts, optimistic version, impact warning, and category operations remain unavailable.
Manage controls require `menu.manage`; deactivation is disabled without a backend
warning, and the helper requires explicit confirmation. IFM-BE-005 tracks counts,
versions, outlet filters, category CRUD/reorder, and impact preview.
