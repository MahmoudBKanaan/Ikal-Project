# IFM data ownership and cache policy

## Rules

The backend owns business truth. TanStack Query owns in-memory server-state snapshots;
feature components own ephemeral form and interaction state; the app store owns only
safe preferences, selected scope IDs, navigation presentation, and non-sensitive
feature flags. Server query data is never duplicated into global UI state.

The default query policy is immediately stale, garbage-collected after five minutes,
refetched on window focus, and retried once. Mutations are never automatically
retried. Backend cache headers and an approved domain contract may require a stricter
policy. Sensitive domains use zero garbage-collection time, no retry, no persistence,
and explicit removal on route exit, logout, or effective-scope change.

No server state is written to localStorage, sessionStorage, IndexedDB, Cache Storage,
service-worker caches, URLs, telemetry, or persisted stores. Browser HTTP caching for
sensitive responses must be prohibited by the backend contract.

## Domain register

| Domain                          | Owner/source                        | Query behavior                                     | Mandatory eviction                                           |
| ------------------------------- | ----------------------------------- | -------------------------------------------------- | ------------------------------------------------------------ |
| Auth/session                    | Backend security API                | No general query cache                             | Logout, expiry, revocation, account disablement              |
| Permissions/effective scopes    | Backend security API                | Immediately stale; memory only                     | Logout, identity change, effective-scope change              |
| Organization/brands/outlets     | Backend organization APIs           | Default; revalidate before action                  | Logout, scope change, server invalidation                    |
| Kitchens                        | Backend kitchen APIs                | Default; revalidate before action                  | Logout, scope change, server invalidation                    |
| Products/menu/availability      | Backend product/menu APIs           | Default; mutation invalidation                     | Logout, scope change, publication/availability mutation      |
| Orders/payments                 | Backend order/payment APIs          | Immediately stale; active polling only by contract | Route exit, logout, scope change, terminal mutation          |
| Customers/addresses/ratings     | Backend customer APIs               | Sensitive policy                                   | Route exit, logout, scope change                             |
| Complaints                      | Backend complaint APIs              | Sensitive policy                                   | Route exit, logout, scope change                             |
| Content/legal documents         | Backend content APIs                | Default; publication invalidation                  | Logout, scope change, publish/version mutation               |
| Recruitment/applicants/CVs      | Backend recruitment/file APIs       | Sensitive policy                                   | Route exit, download completion, logout, scope change        |
| Employees/HR requests/documents | Backend HR/file APIs                | Sensitive policy                                   | Route exit, download completion, logout, scope change        |
| Audit/security events           | Backend audit/security APIs         | Sensitive policy; no retry                         | Route exit, logout, scope change                             |
| Reports/exports                 | Backend report/file APIs            | Sensitive policy; no persistence                   | Download completion/expiry, route exit, logout, scope change |
| Settings/configuration          | Backend configuration APIs          | Default; mutation invalidation                     | Logout, scope change, server invalidation                    |
| Files/signed URLs/object URLs   | Backend file API and browser memory | No reusable general cache                          | Use/expiry, route exit, logout, scope change                 |
| Notifications                   | Backend notification API            | Immediately stale                                  | Logout, identity change, scope change                        |
| Safe UI preferences             | App store                           | Not server state                                   | Reset action; no persistence before approved policy          |
| Selected scope IDs              | App store; validated by backend     | IDs only; not proof of access                      | Logout or loss of effective scope                            |
| Feature flags                   | Deployment/backend configuration    | Non-sensitive values only                          | Release/config refresh and logout                            |

Post-MVP domains inherit the same rules but remain absent from routes, prefetching,
background requests, and production behavior until explicitly activated.

## Enforced query contract

Every query key begins with its registered domain and includes all applicable scope
IDs, a resource name, and normalized parameters. `cachePolicyFor` applies the default
or sensitive lifetime and marks persistence forbidden. Logout and scope change clear
all server state; account disablement and permission refresh remove sensitive domains
then invalidate remaining active queries for authorization-aware refetch.

Cached safe reads may render while online revalidation occurs. The cache is never
proof of permission, scope, lifecycle, totals, or availability. Mutations fail closed
offline. Optimistic state is allowed only when a feature explicitly selects the
safe-with-revert policy and supplies a rollback snapshot; lifecycle actions always
wait for and reconcile from the server response.
