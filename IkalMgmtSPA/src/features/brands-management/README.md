# Brands Management

Private lazy `/brands`, gated by `brandsManagement` default false. Models are dynamic;
permissions for brand read/manage and outlet/kitchen reads remain independent. Reads
use all five scope dimensions. The desktop shell collapses to one tablet/mobile column.
ADR-024 and IFM-BE-019 block activation.

Arabic/English labels and names plus bidi-isolated codes/UUIDs are implemented. Riyadh
time and currency are not applicable because the verified brand response contains no
instant or money fields. Loading, empty, filtered-empty, permission-limited,
validation, conflict, rate-limit, integration-error, offline, disabled, submitting,
concealed-not-found, and success states are accessible.

Brand payloads are prohibited from URLs, persistent storage, logs, analytics,
screenshots, real-data fixtures, and stale caches. Tests cover strict adaptation,
rendering, validation, permissions, all scopes, every state, privacy, bidi, and
Arabic/English. Desktop/mobile E2E covers the disabled route and refresh; live happy
path, denial, session expiry, and backend failure await activation.

## API and lifecycle

Verified calls are brand search/detail/create/update/activate/deactivate. Create, edit,
activate, and deactivate clients never retry mutations. Lifecycle changes require
explicit confirmation; deactivation requires a reason; a differing active brand scope
fails closed.

Brand code uniqueness and outlet/kitchen relationship failures are displayed only from
backend `409`/`422` responses. Conflict recovery reloads the latest server record and
requires explicit reapplication. After lifecycle changes, management/selector,
outlet/kitchen, menu, and content queries are invalidated.

The implemented model covers bilingual names/descriptions, code, type, positioning,
optional legal entity, and status. Outlet/kitchen relationship and app/SPA presence
fields remain blocked by IFM-BE-019.

Product, backend, security/privacy, accessibility, and QA reviewers/evidence links are
unassigned; SCR-22-099 remains blocked.
