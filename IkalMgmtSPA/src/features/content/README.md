# Content feature

Owns public content management presentation. Publication and legal-document version
state come exclusively from the backend.

`/content` is private and lazy. `publicContentEditor` defaults false, so there is no
navigation or request. Page DTOs are adapted into strict frontend models; permissions
for content, contact messages, and files remain independent. Reads reserve
`["content",companyId,legalEntityId,brandId,outletId,kitchenId]`. The desktop
content/sidebar layout collapses to one column for tablet/mobile without hover-only
controls. ADR-023 and IFM-BE-018 block activation.

Arabic/English labels, bidi-isolated slugs, and `Asia/Riyadh` publication times are
implemented. Currency is not applicable because verified content DTOs contain no money
fields. Loading, empty, filtered-empty, permission-limited, validation, conflict,
rate-limit, integration-error, offline, disabled, submitting, concealed-not-found, and
success states are accessible.

Draft content, contact messages, signed URLs, and real user data are prohibited from
URLs, persistent storage, logs, analytics, screenshots, fixtures, and stale caches.

## API inventory and evidence

Verified backend calls include page list/create/update/publish; block, banner, FAQ, and
legal-document create/update; and a separately permissioned contact-message list.
Because blocks, banners, FAQs, and legal documents have no management list/detail
reads, their editor controls remain hidden rather than reconstructing state locally.
Generated OpenAPI operation IDs/types remain blocked by API-001 and IFM-BE-018. There
are no production-shaped fixtures while disabled; future fixtures must be synthetic,
bilingual, scope-isolated, and contain no drafts, contact PII, or signed URLs.

Unit tests cover strict adaptation, permissions, all scopes, state/error rendering,
privacy policy, Arabic/English, bidi, and Riyadh time. Desktop/mobile E2E covers direct
URL, refresh, disabled behavior, and zero requests. Functional happy path, denial,
session expiry, and backend failure await activation. Product, backend,
security/privacy, accessibility, and QA acceptance owners/evidence links are unassigned.

## CMS structure and activation boundary

The information architecture contains pages, blocks, banners, FAQs, legal documents,
contact messages, and files. Bilingual title/body fields, server-sanitization notices,
and asset selection reuse shared design-system controls. Validation requires both
languages. Upload execution remains governed by the private file flow and `file.manage`.

Reorder, version notes, protected preview, unpublish, and publication audit results are
unavailable. Anonymous draft preview is prohibited. Existing page publish requires
explicit confirmation, but cannot be activated until the server returns an approved
publication/audit result.

Desktop editing uses a split editor/local-summary layout. At tablet/mobile widths it
becomes a single full-page column with the same bilingual fields and asset control.
The local summary is explicitly not a protected or public preview.

Contact messages use a separate `content.contact_message.read` queue key and a
privacy-minimal triage model containing only opaque ID, status, source, and submission
time. Sender identity, contact data, subject, and message body are excluded from queue
models; free-text search is excluded from URLs. The queue is read-only, non-persistent,
and detail remains on-demand.

Product, backend, security/privacy, accessibility, and QA reviewers and durable
evidence links remain unassigned. SCR-21-099 cannot be completed.
