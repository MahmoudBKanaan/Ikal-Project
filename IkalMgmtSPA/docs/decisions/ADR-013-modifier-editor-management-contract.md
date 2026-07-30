# ADR-013: Modifier Editor management contract

Status: Proposed

The KB classifies Modifier Editor PARTIAL and requires new CRUD contracts. Backend DTOs,
repositories, public projection, and order-selection validation exist, but no
authenticated management controller exposes modifier groups, modifiers, ordering, or
item assignments. Internal Java services and public responses are not IFM contracts.

Register `/menu/modifiers` as a lazy route behind `modifierEditor`, default false.
Backend-shaped view adapters may be prepared, including exact signed decimal-string
price deltas, but no request, prefetch, navigation, or functional CRUD may activate
until frozen OpenAPI operations exist. Reads require exact `menu.read`; mutations
require exact `menu.manage`; backend scope and authorization remain final.
