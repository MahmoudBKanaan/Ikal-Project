# ADR-010: Menu List activation and brand scope

Status: Proposed

The backend implements `GET /api/v1/menu` with required `brandId` and `menu.read`, plus
mutations protected by `menu.manage`. The screen is marked READY, but the frontend has
no authoritative session permission/scope projection, frozen OpenAPI, or approved
P0D-009 operating hierarchy.

The lazy route, backend-verified adapter, responsive cards, and separate read/manage
presentation may be implemented behind `menuList`, default false. No navigation,
request, prefetch, or functional direct access is permitted until the current brand is
backend-granted and `menu.read` is effective. `menu.manage` never follows from read.
