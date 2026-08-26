# Menu List

The lazy private route is `/menus`. Menu navigation becomes a link only when `menuList`
is explicitly enabled; the flag defaults false and direct access fails closed.

Verified backend contract:

- menu aggregates use `/api/v1/menus` and generated operations `searchMenus`,
  `createMenu`, `getMenu`, `updateMenu`, `activateMenu`, and `deactivateMenu`
- categories are nested under `/api/v1/menus/{id}/categories` and use the stable
  `searchMenuCategories`, `createMenuCategory`, `getMenuCategory`,
  `updateMenuCategory`, `reorderMenuCategories`, `activateMenuCategory`, and
  `deactivateMenuCategory` operations
- menu items remain under the distinct KB namespace `/api/v1/menu/items`; the
  singular path is never used for menu aggregates or categories
- required query: `brandId`
- read permission: `menu.read`
- mutation permission: `menu.manage`
- response: `ApiResponse<List<MenuResponse>>`

The adapter exposes menu ID, brand ID, bilingual name, status, and optimistic version. The query key
contains all five scope dimensions. Shared scope transitions cancel and clear
incompatible menu data.

Read-only users see cards but no create/edit action. Manage actions render only from
an effective `menu.manage` signal and remain subject to backend 403/404. Responsive
cards provide equivalent desktop/tablet/mobile controls. All menu aggregate and category
requests are resolved from the generated operation registry.

Arabic RTL and English LTR names and labels use the selected locale. Raw identifiers
are not displayed. `MenuResponse` has no timestamp or monetary value, so Riyadh and
currency formatting are not applicable.

Presentation covers loading, true-empty, filtered-empty, permission-limited,
validation, conflict, rate-limit, integration error, offline, disabled/submitting, and
success. No live menu data enters URLs, storage, logs, analytics, screenshots,
fixtures, or persistent caches.

Component evidence covers adapter validation, scope keys, read/manage visibility,
states, errors, RTL/LTR, hierarchical categories, and versioned mutation bodies.

The list supports local search/status filtering over the authorized response and stable
name sorting. Brand is fixed by active scope. Outlet filtering is not rendered because
the operation does not support it. Detail links use `/menus/:menuId`.

Counts and impact preview remain unavailable. Manage controls require `menu.manage`;
deactivation requires a reason and explicit confirmation. Menu and category update,
lifecycle, and sibling-only reorder operations submit the server version. The backend
rejects stale versions, category cycles, and duplicate sibling ordering.
