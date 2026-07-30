# ADR-014: Offers Editor post-MVP quarantine

Status: Proposed

The screen list calls Offers Editor PARTIAL, while the KB states advanced
coupons/offers are post-MVP unless separately activated and the backend `coupon`
package is explicitly QUARANTINED. No management API, permission code, financial rule,
eligibility rule, lifecycle, or audit contract exists.

Register `/offers` only as a lazy hidden route behind `offersEditor`, default false.
Do not create business view models, permissions, CRUD, success presentation, request,
prefetch, or navigation until P0D-006 activates the module and a frozen OpenAPI plus
permission/scope contract exists. Contract-unavailable state scaffolding is allowed
because it cannot represent functional production behavior.
