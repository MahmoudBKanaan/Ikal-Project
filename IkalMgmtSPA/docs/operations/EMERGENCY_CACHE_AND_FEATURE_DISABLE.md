# Emergency cache invalidation and feature disable

## Cache invalidation

1. Identify affected environment, release, query domains and scopes.
2. Stop affected mutations and cancel in-flight requests.
3. Invalidate or clear only the affected server-state keys when safe; use full
   sensitive runtime cleanup for logout, revocation or suspected disclosure.
4. Purge only approved CDN HTML/runtime-config objects. Fingerprinted immutable assets
   are not overwritten; promote a new artifact or roll back.
5. Confirm sensitive API, export and signed-download paths were never CDN cached.
6. Record reason, operator, time, affected release/scopes and validation evidence.

## Emergency feature disable

The backend/deployment activation source is authoritative. Set the affected feature
false, remove navigation and prefetch, cancel requests, clear incompatible caches,
close sensitive detail views, and route users to a safe available destination. A local
browser override is prohibited.

Disabling a UI feature does not reverse committed backend mutations. Coordinate
backend/provider containment and preserve audit history. Re-enable only through the
normal approval, compatibility and staged-rollout gates.

Because BKG-029 is unresolved, production remote disable is not yet operationally
available; all source defaults remain fail-closed.
